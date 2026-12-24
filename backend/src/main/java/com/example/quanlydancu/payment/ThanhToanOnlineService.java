package com.example.quanlydancu.payment;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.exception.BusinessException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.repository.GiaoDichThanhToanRepository;
import com.example.quanlydancu.repository.ThuPhiHoKhauRepository;
import com.example.quanlydancu.service.ThuPhiHoKhauService;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ThanhToanOnlineService {

    private final Map<KenhThanhToan, CongThanhToan> cacCong;
    private final KenhThanhToan kenhOnline;
    private final ThuPhiHoKhauService thuPhiService;
    private final GhiNhanThanhToanService ghiNhan;
    private final ThuPhiHoKhauRepository thuPhiRepo;
    private final GiaoDichThanhToanRepository giaoDichRepo;
    private final EntityManager em;

    public ThanhToanOnlineService(List<CongThanhToan> cacCong, @Value("${app.kenh-online}") KenhThanhToan kenhOnline,
                                  ThuPhiHoKhauService thuPhiService, GhiNhanThanhToanService ghiNhan,
                                  ThuPhiHoKhauRepository thuPhiRepo, GiaoDichThanhToanRepository giaoDichRepo,
                                  EntityManager em) {
        this.cacCong = cacCong.stream().collect(Collectors.toMap(CongThanhToan::kenh, Function.identity()));
        this.kenhOnline = kenhOnline;
        this.thuPhiService = thuPhiService;
        this.ghiNhan = ghiNhan;
        this.thuPhiRepo = thuPhiRepo;
        this.giaoDichRepo = giaoDichRepo;
        this.em = em;
        if (!this.cacCong.containsKey(kenhOnline)) {
            throw new IllegalStateException("KENH_ONLINE không hợp lệ: " + kenhOnline);
        }
    }

    /** @param truong xem {@link CongThanhToan.TrangThanhToan} */
    public record KetQuaTao(String maGiaoDich, String url, Map<String, String> truong) {}

    @Transactional
    public KetQuaTao tao(Long hoKhauId, Long dotThuPhiId, String ip, String nguoiTao) {
        congDangDung();
        return taoChoKhoan(thuPhiService.layHoacTaoKhoanBatBuoc(hoKhauId, dotThuPhiId).getId(), true, ip, nguoiTao);
    }

    /**
     * Tạo giao dịch cho khoản đã có. Người gọi phải kiểm tra trước là người dùng được trả khoản này.
     *
     * @param choPhepTrung vẫn tạo khi khoản đang có giao dịch chờ kết quả; cả hai cùng thành công thì thành NOP_THUA
     */
    @Transactional
    public KetQuaTao taoChoKhoan(Long khoanId, boolean choPhepTrung, String ip, String nguoiTao) {
        CongThanhToan cong = congDangDung();
        ThuPhiHoKhau khoan = thuPhiRepo.khoaTheoId(khoanId).orElseThrow();
        if (khoan.getTrangThai() != TrangThaiThuPhi.CHUA_NOP) {
            throw new BusinessException("Khoản này đã được nộp");
        }
        if (khoan.getTongPhi().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Khoản này không có số tiền phải thu");
        }
        // Khoản đang bị khoá dòng nên hai tab bấm cùng lúc cũng chỉ một bên tạo được
        if (!choPhepTrung && giaoDichRepo.existsByThuPhiIdAndKenhNotAndTrangThai(
                khoanId, KenhThanhToan.TIEN_MAT, TrangThaiGiaoDich.CHO)) {
            throw new BusinessException("Khoản này đang có giao dịch chờ kết quả");
        }
        GiaoDichThanhToan gd = giaoDichRepo.save(GiaoDichThanhToan.builder()
                .thuPhi(khoan)
                .kenh(cong.kenh())
                .maGiaoDich(khoanId + "T" + System.currentTimeMillis())
                .soTien(khoan.getTongPhi())
                .trangThai(TrangThaiGiaoDich.CHO)
                .ngayTao(LocalDateTime.now(VnpayGateway.GIO_VN))
                .nguoiThucHien(nguoiTao)
                .build());
        CongThanhToan.TrangThanhToan trang = cong.taoTrang(gd, ip);
        return new KetQuaTao(gd.getMaGiaoDich(), trang.url(), trang.truong());
    }

    private CongThanhToan congDangDung() {
        CongThanhToan cong = cacCong.get(kenhOnline);
        if (!cong.daCauHinh()) {
            throw new BusinessException("Chưa cấu hình cổng thanh toán trên máy chủ");
        }
        return cong;
    }

    /**
     * Ghi nhận kết quả cổng thanh toán báo về. Người gọi phải bảo đảm kết quả là thật (đúng chữ ký, hoặc tự đi hỏi).
     *
     * @return mã RspCode theo quy định của VNPAY, dùng chung cho mọi cổng
     */
    @Transactional
    public String xuLyKetQua(KenhThanhToan kenh, KetQuaGiaoDich kq) {
        GiaoDichThanhToan gd = giaoDichRepo.khoaTheoMa(kenh, kq.maGiaoDich()).orElse(null);
        if (gd == null) {
            return "01";
        }
        // Bản đã nạp từ trước khi khoá có thể cũ: IPN và trang kết quả thường tới cùng lúc
        em.refresh(gd);
        if (kq.soTien() == null || gd.getSoTien().compareTo(kq.soTien()) != 0) {
            return "04";
        }
        // Giao dịch bị coi là thất bại vì quá hạn vẫn có thể được báo thành công muộn
        boolean thanhCongMuon = gd.getTrangThai() == TrangThaiGiaoDich.THAT_BAI && kq.thanhCong();
        if (gd.getTrangThai() != TrangThaiGiaoDich.CHO && !thanhCongMuon) {
            return "02";
        }
        gd.setMaPhanHoi(kq.maPhanHoi());
        gd.setMaNganHang(kq.nganHang());
        gd.setMaGiaoDichNgoai(kq.maGiaoDichNgoai());
        if (kq.thanhCong()) {
            ghiNhan.thanhCong(gd, kq.ngayThanhToan() != null ? kq.ngayThanhToan() : LocalDateTime.now(VnpayGateway.GIO_VN));
        } else {
            gd.setTrangThai(TrangThaiGiaoDich.THAT_BAI);
        }
        log.info("{} {}: {}", kenh, gd.getMaGiaoDich(), gd.getTrangThai());
        return "00";
    }

    /** Hỏi lại cổng thanh toán nếu giao dịch còn chờ. Nhờ vậy chạy trên máy không có IPN vẫn gạch nợ được. */
    @Transactional
    public GiaoDichResponseDto kiemTra(String maGiaoDich) {
        GiaoDichThanhToan gd = giaoDichRepo.findByKenhNotAndMaGiaoDich(KenhThanhToan.TIEN_MAT, maGiaoDich)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy giao dịch " + maGiaoDich));
        if (gd.getTrangThai() == TrangThaiGiaoDich.CHO) {
            hoiLai(gd);
        }
        return GiaoDichResponseDto.tu(gd);
    }

    /**
     * SePay báo một đơn có thay đổi. Nội dung IPN không được dùng để gạch nợ mà chỉ là lời nhắc đi hỏi lại SePay,
     * nên IPN giả mạo không gây hại. Giao dịch đã coi là quá hạn cũng được hỏi lại vì tiền có thể tới muộn.
     *
     * @return false nếu chưa xác nhận được với SePay và cần được báo lại
     */
    @Transactional
    public boolean nhanBaoSepay(String maGiaoDich) {
        GiaoDichThanhToan gd = giaoDichRepo.findByKenhAndMaGiaoDich(KenhThanhToan.SEPAY, maGiaoDich).orElse(null);
        if (gd == null) {
            log.warn("IPN SePay cho giao dịch không có: {}", maGiaoDich);
            return true;
        }
        if (gd.getTrangThai() != TrangThaiGiaoDich.THANH_CONG) {
            hoiLai(gd);
        }
        return gd.getTrangThai() == TrangThaiGiaoDich.THANH_CONG;
    }

    private void hoiLai(GiaoDichThanhToan gd) {
        CongThanhToan cong = cacCong.get(gd.getKenh());
        KetQuaTruyVan kq = cong.truyVan(gd);
        switch (kq.loai()) {
            case THANH_CONG, THAT_BAI -> {
                String ma = xuLyKetQua(gd.getKenh(), kq.chiTiet());
                if (!ma.equals("00") && !ma.equals("02")) {
                    log.warn("Không ghi nhận được kết quả truy vấn {}: {}", gd.getMaGiaoDich(), ma);
                }
            }
            case CHUA_XONG -> {
                LocalDateTime hetHan = gd.getNgayTao().plusMinutes(VnpayGateway.HET_HAN_PHUT + 5);
                if (gd.getTrangThai() == TrangThaiGiaoDich.CHO
                        && LocalDateTime.now(VnpayGateway.GIO_VN).isAfter(hetHan)) {
                    cong.huy(gd);
                    gd.setTrangThai(TrangThaiGiaoDich.THAT_BAI);
                    gd.setMaPhanHoi("HET_HAN");
                }
            }
            case KHONG_RO -> { } // giữ nguyên, lần sau hỏi lại
        }
    }

    public List<String> maDangCho() {
        return giaoDichRepo.findByKenhNotAndTrangThaiAndNgayTaoBefore(KenhThanhToan.TIEN_MAT, TrangThaiGiaoDich.CHO,
                        LocalDateTime.now(VnpayGateway.GIO_VN).minusMinutes(2))
                .stream().map(GiaoDichThanhToan::getMaGiaoDich).toList();
    }
}
