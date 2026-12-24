package com.example.quanlydancu.payment;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.repository.GiaoDichThanhToanRepository;
import com.example.quanlydancu.repository.ThuPhiHoKhauRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Nơi duy nhất chuyển khoản phải thu sang trạng thái đã nộp, dùng chung cho mọi kênh. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(propagation = Propagation.MANDATORY)
public class GhiNhanThanhToanService {

    private final GiaoDichThanhToanRepository giaoDichRepo;
    private final ThuPhiHoKhauRepository thuPhiRepo;
    private final EntityManager em;

    public void thuTienMat(ThuPhiHoKhau khoan, LocalDate ngayThu, String nguoiThu) {
        GiaoDichThanhToan gd = giaoDichRepo.save(GiaoDichThanhToan.builder()
                .thuPhi(khoan)
                .kenh(KenhThanhToan.TIEN_MAT)
                .maGiaoDich("TM-" + UUID.randomUUID())
                .soTien(khoan.getTongPhi())
                .trangThai(TrangThaiGiaoDich.CHO)
                .ngayTao(LocalDateTime.now())
                .nguoiThucHien(nguoiThu)
                .build());
        thanhCong(gd, ngayThu.atStartOfDay());
    }

    /** Người gọi phải bảo đảm giao dịch đang ở trạng thái CHO. */
    public void thanhCong(GiaoDichThanhToan gd, LocalDateTime thoiDiem) {
        gd.setTrangThai(TrangThaiGiaoDich.THANH_CONG);
        gd.setNgayThanhToan(thoiDiem);

        ThuPhiHoKhau khoan = thuPhiRepo.khoaTheoId(gd.getThuPhi().getId()).orElseThrow();
        em.refresh(khoan); // bản nạp trước khi khoá có thể cũ
        switch (khoan.getTrangThai()) {
            case CHUA_NOP -> {
                khoan.setTrangThai(TrangThaiThuPhi.DA_NOP);
                khoan.setNgayThu(thoiDiem.toLocalDate());
            }
            case DA_NOP, NOP_THUA -> khoan.setTrangThai(TrangThaiThuPhi.NOP_THUA);
            // Tiền đã vào nhưng khoản đã huỷ: giữ giao dịch để kế toán thấy khi đối soát
            case DA_HUY -> log.warn("Giao dịch {} thành công cho khoản đã huỷ id={}", gd.getMaGiaoDich(), khoan.getId());
        }
    }
}
