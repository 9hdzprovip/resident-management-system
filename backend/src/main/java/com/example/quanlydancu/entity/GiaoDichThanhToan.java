package com.example.quanlydancu.entity;

import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Một lần trả tiền cho một khoản phải thu. Không bao giờ xoá, chỉ đổi trạng thái. */
@Entity
@Table(name = "giao_dich_thanh_toan")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class GiaoDichThanhToan {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "thu_phi_id", nullable = false)
    private ThuPhiHoKhau thuPhi;

    @Enumerated(EnumType.STRING)
    private KenhThanhToan kenh;

    /** Mã do hệ thống sinh, duy nhất trong mỗi kênh. Với VNPAY là vnp_TxnRef. */
    private String maGiaoDich;

    @Column(precision = 15, scale = 2)
    private BigDecimal soTien;

    @Enumerated(EnumType.STRING)
    private TrangThaiGiaoDich trangThai;

    private LocalDateTime ngayTao;
    private LocalDateTime ngayThanhToan;
    private String maPhanHoi;
    private String maNganHang;
    private String maGiaoDichNgoai;
    private String nguoiThucHien;
}
