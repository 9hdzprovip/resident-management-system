package com.example.quanlydancu.thongbao;

import com.example.quanlydancu.baocao.BienLaiService;
import com.example.quanlydancu.entity.TaiKhoan;
import com.example.quanlydancu.entity.ThuDienTu;
import com.example.quanlydancu.entity.ThuDienTu.Loai;
import com.example.quanlydancu.entity.ThuDienTu.TrangThai;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.repository.TaiKhoanRepository;
import com.example.quanlydancu.repository.ThuDienTuRepository;
import com.example.quanlydancu.repository.ThuPhiHoKhauRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Email cho cư dân: biên lai sau khi nộp và nhắc trước hạn. Phần thanh toán không biết tới email; ở đây tự quét
 * khoản cần báo rồi xếp vào bảng {@code thu_dien_tu}, nhờ vậy lỗi gửi thư không ảnh hưởng tới gạch nợ.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    static final int NHAC_TRUOC_NGAY = 3;
    static final int TOI_DA_LAN_THU = 6;
    private static final LocalTime NHAC_TU = LocalTime.of(8, 0), NHAC_DEN = LocalTime.of(20, 0);
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EmailProperties cauHinh;
    private final JavaMailSender mail;
    private final ThuDienTuRepository thuRepo;
    private final ThuPhiHoKhauRepository thuPhiRepo;
    private final TaiKhoanRepository taiKhoanRepo;
    private final BienLaiService bienLai;

    public boolean dangBat() {
        return cauHinh.bat();
    }

    /** Tìm khoản cần báo và xếp hàng. Unique index bảo đảm không có thư trùng dù chạy lại. */
    @Transactional
    public void xepHang(LocalDateTime luc) {
        // Chỉ lùi hai ngày: hộ vừa đăng ký email không bị gửi lại mọi biên lai cũ
        thuRepo.canGuiBienLai(luc.minusDays(2)).forEach(g -> them(Loai.BIEN_LAI, g.getThuPhi().getId(), g.getId(), luc));
        LocalTime gio = luc.toLocalTime();
        if (!gio.isBefore(NHAC_TU) && gio.isBefore(NHAC_DEN)) {
            thuRepo.canNhacHan(luc.toLocalDate(), luc.toLocalDate().plusDays(NHAC_TRUOC_NGAY))
                    .forEach(t -> them(Loai.NHAC_HAN, t.getId(), null, luc));
        }
    }

    private void them(Loai loai, Long thuPhiId, Long giaoDichId, LocalDateTime luc) {
        thuRepo.save(ThuDienTu.builder().loai(loai).thuPhiId(thuPhiId).giaoDichId(giaoDichId)
                .trangThai(TrangThai.CHO).ngayTao(luc).guiSau(luc).build());
    }

    public List<Long> dangCho(LocalDateTime luc) {
        return thuRepo.findTop50ByTrangThaiAndGuiSauLessThanEqualOrderByIdAsc(TrangThai.CHO, luc)
                .stream().map(ThuDienTu::getId).toList();
    }

    /** Gửi một thư. Lỗi thì hẹn thử lại, mỗi lần cách xa gấp đôi, tổng cộng khoảng hai tiếng rưỡi. */
    @Transactional
    public void gui(Long id, LocalDateTime luc) {
        ThuDienTu thu = thuRepo.findById(id).orElseThrow();
        ThuPhiHoKhau khoan = thuPhiRepo.findById(thu.getThuPhiId()).orElseThrow();
        String nguoiNhan = taiKhoanRepo.findByHoKhauId(khoan.getHoKhau().getId()).map(TaiKhoan::getEmail).orElse(null);
        boolean conCan = thu.getLoai() == Loai.BIEN_LAI
                ? khoan.getTrangThai().daThu() : khoan.getTrangThai() == TrangThaiThuPhi.CHUA_NOP;
        if (nguoiNhan == null || !conCan) {
            thu.setTrangThai(TrangThai.BO_QUA);
            return;
        }
        try {
            mail.send(soan(thu.getLoai(), khoan, nguoiNhan));
            thu.setTrangThai(TrangThai.DA_GUI);
            thu.setNgayGui(luc);
        } catch (MailException | MessagingException e) {
            thu.setSoLanThu(thu.getSoLanThu() + 1);
            if (thu.getSoLanThu() >= TOI_DA_LAN_THU) {
                thu.setTrangThai(TrangThai.LOI);
            } else {
                thu.setGuiSau(luc.plusMinutes(5L << (thu.getSoLanThu() - 1)));
            }
            // Thông báo của máy chủ SMTP có thể kèm địa chỉ người nhận nên chỉ ghi loại lỗi
            log.warn("Gửi email id={} lỗi lần {}: {}", id, thu.getSoLanThu(), e.getClass().getSimpleName());
        }
    }

    /** Email đi qua nhiều máy chủ nên chỉ ghi số hộ, không ghi họ tên hay địa chỉ trong nội dung. */
    private MimeMessage soan(Loai loai, ThuPhiHoKhau khoan, String nguoiNhan) throws MessagingException {
        String dot = khoan.getDotThuPhi().getTenDot().replaceAll("\\s+", " ");
        String ho = khoan.getHoKhau().getSoHoKhau();
        String tien = tien(khoan.getTongPhi());
        MimeMessage thu = mail.createMimeMessage();
        MimeMessageHelper soan = new MimeMessageHelper(thu, loai == Loai.BIEN_LAI, StandardCharsets.UTF_8.name());
        soan.setFrom(cauHinh.from());
        soan.setTo(nguoiNhan);
        String cuoi = """

                Xem các khoản của hộ mình: %s/cu-dan
                Không muốn nhận email nữa thì xoá địa chỉ email ở trang trên.
                """.formatted(cauHinh.webUrl());
        if (loai == Loai.BIEN_LAI) {
            soan.setSubject("Đã nhận tiền: " + dot);
            soan.setText("""
                    Hộ %s đã nộp %s cho khoản "%s".
                    Biên lai nằm trong file đính kèm.
                    """.formatted(ho, tien, dot) + cuoi);
            soan.addAttachment("bien-lai-" + khoan.getId() + ".pdf",
                    new ByteArrayResource(bienLai.taoPdf(khoan.getId())), "application/pdf");
        } else {
            String han = NGAY.format(khoan.getDotThuPhi().getNgayKetThuc());
            soan.setSubject("Sắp tới hạn nộp: " + dot);
            soan.setText("""
                    Hộ %s còn khoản "%s" chưa nộp.
                    Số tiền: %s
                    Hạn nộp: %s
                    Nếu vừa nộp xong thì bạn có thể bỏ qua email này.
                    """.formatted(ho, dot, tien, han) + cuoi);
        }
        return thu;
    }

    private static String tien(BigDecimal soTien) {
        return String.format(Locale.forLanguageTag("vi-VN"), "%,.0f đồng", soTien);
    }
}
