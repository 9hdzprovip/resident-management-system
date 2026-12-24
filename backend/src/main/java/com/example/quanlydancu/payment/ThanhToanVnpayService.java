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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ThanhToanVnpayService {

    private final VnpayProperties cauHinh;
    private final VnpayGateway vnpay;
    private final ThuPhiHoKhauService thuPhiService;
    private final GhiNhanThanhToanService ghiNhan;
    private final ThuPhiHoKhauRepository thuPhiRepo;
    private final GiaoDichThanhToanRepository giaoDichRepo;

    public record KetQuaTao(String maGiaoDich, String url) {}

    @Transactional
    public KetQuaTao tao(Long hoKhauId, Long dotThuPhiId, String ip, String nguoiTao) {
        kiemTraCauHinh();
        return taoChoKhoan(thuPhiService.layHoacTaoKhoanBatBuoc(hoKhauId, dotThuPhiId).getId(), true, ip, nguoiTao);
    }

    /**
     * Tạo giao dịch cho khoản đã có. Người gọi phải kiểm tra trước là người dùng được trả khoản này.
     *
     * @param choPhepTrung vẫn tạo khi khoản đang có giao dịch chờ kết quả; cả hai cùng thành công thì thành NOP_THUA
     */
    @Transactional
    public KetQuaTao taoChoKhoan(Long khoanId, boolean choPhepTrung, String ip, String nguoiTao) {
        kiemTraCauHinh();
        ThuPhiHoKhau khoan = thuPhiRepo.khoaTheoId(khoanId).orElseThrow();
        if (khoan.getTrangThai() != TrangThaiThuPhi.CHUA_NOP) {
            throw new BusinessException("Khoản này đã được nộp");
        }
        if (khoan.getTongPhi().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Khoản này không có số tiền phải thu");
        }
        // Khoản đang bị khoá dòng nên hai tab bấm cùng lúc cũng chỉ một bên tạo được
        if (!choPhepTrung && giaoDichRepo.existsByThuPhiIdAndKenhAndTrangThai(
                khoanId, KenhThanhToan.VNPAY, TrangThaiGiaoDich.CHO)) {
            throw new BusinessException("Khoản này đang có giao dịch chờ kết quả");
        }
        GiaoDichThanhToan gd = giaoDichRepo.save(GiaoDichThanhToan.builder()
                .thuPhi(khoan)
                .kenh(KenhThanhToan.VNPAY)
                .maGiaoDich(khoanId + "T" + System.currentTimeMillis())
                .soTien(khoan.getTongPhi())
                .trangThai(TrangThaiGiaoDich.CHO)
                .ngayTao(LocalDateTime.now(VnpayGateway.GIO_VN))
                .nguoiThucHien(nguoiTao)
                .build());
        return new KetQuaTao(gd.getMaGiaoDich(), vnpay.taoUrlThanhToan(gd, payUrl(), ip));
    }

    private void kiemTraCauHinh() {
        if (!cauHinh.daCauHinh()) {
            throw new BusinessException("Chưa cấu hình VNPAY trên máy chủ");
        }
    }

    private String payUrl() {
        return cauHinh.giaLap()
                ? ServletUriComponentsBuilder.fromCurrentContextPath().path(GiaLapVnpayController.DUONG_DAN).toUriString()
                : cauHinh.payUrl();
    }

    /**
     * Ghi nhận kết quả VNPAY báo về. Người gọi phải kiểm tra chữ ký trước.
     *
     * @return mã RspCode theo quy định của VNPAY
     */
    @Transactional
    public String xuLyKetQua(KetQuaVnpay kq) {
        GiaoDichThanhToan gd = giaoDichRepo.khoaTheoMa(KenhThanhToan.VNPAY, kq.maGiaoDich()).orElse(null);
        if (gd == null) {
            return "01";
        }
        if (!VnpayGateway.soTienVnpay(gd.getSoTien()).equals(kq.soTien())) {
            return "04";
        }
        // Giao dịch bị coi là thất bại vì quá hạn vẫn có thể được báo thành công muộn
        boolean thanhCongMuon = gd.getTrangThai() == TrangThaiGiaoDich.THAT_BAI && kq.thanhCong();
        if (gd.getTrangThai() != TrangThaiGiaoDich.CHO && !thanhCongMuon) {
            return "02";
        }
        gd.setMaPhanHoi(kq.maPhanHoi());
        gd.setMaNganHang(kq.nganHang());
        gd.setMaGiaoDichNgoai(kq.maGiaoDichVnpay());
        if (kq.thanhCong()) {
            ghiNhan.thanhCong(gd, thoiDiem(kq.ngayThanhToan()));
        } else {
            gd.setTrangThai(TrangThaiGiaoDich.THAT_BAI);
        }
        log.info("VNPAY {}: {}", gd.getMaGiaoDich(), gd.getTrangThai());
        return "00";
    }

    /** Hỏi lại VNPAY nếu giao dịch còn chờ. Nhờ vậy chạy trên máy không có IPN vẫn gạch nợ được. */
    @Transactional
    public GiaoDichResponseDto kiemTra(String maGiaoDich) {
        GiaoDichThanhToan gd = giaoDichRepo.findByKenhAndMaGiaoDich(KenhThanhToan.VNPAY, maGiaoDich)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy giao dịch " + maGiaoDich));
        if (gd.getTrangThai() == TrangThaiGiaoDich.CHO) {
            KetQuaTruyVan kq = vnpay.truyVan(gd);
            switch (kq.loai()) {
                case THANH_CONG, THAT_BAI -> {
                    String ma = xuLyKetQua(kq.chiTiet());
                    if (!ma.equals("00")) {
                        log.warn("Không ghi nhận được kết quả truy vấn {}: {}", maGiaoDich, ma);
                    }
                }
                case CHUA_XONG -> {
                    LocalDateTime hetHan = gd.getNgayTao().plusMinutes(VnpayGateway.HET_HAN_PHUT + 5);
                    if (LocalDateTime.now(VnpayGateway.GIO_VN).isAfter(hetHan)) {
                        gd.setTrangThai(TrangThaiGiaoDich.THAT_BAI);
                        gd.setMaPhanHoi("HET_HAN");
                    }
                }
                case KHONG_RO -> { } // giữ nguyên, lần sau hỏi lại
            }
        }
        return GiaoDichResponseDto.tu(gd);
    }

    public List<String> maDangCho() {
        return giaoDichRepo.findByKenhAndTrangThaiAndNgayTaoBefore(KenhThanhToan.VNPAY, TrangThaiGiaoDich.CHO,
                        LocalDateTime.now(VnpayGateway.GIO_VN).minusMinutes(2))
                .stream().map(GiaoDichThanhToan::getMaGiaoDich).toList();
    }

    private static LocalDateTime thoiDiem(String payDate) {
        try {
            return LocalDateTime.parse(payDate, VnpayGateway.DINH_DANG);
        } catch (DateTimeParseException | NullPointerException e) {
            return LocalDateTime.now(VnpayGateway.GIO_VN);
        }
    }
}
