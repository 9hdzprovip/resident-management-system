package com.example.quanlydancu.entity;

import com.example.quanlydancu.enums.BienDongType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bien_dong")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class BienDong {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(length = 50, nullable = false)
    private BienDongType loai;              // ENUM stored as VARCHAR

    @Column(name = "noi_dung", length = 1000)
    private String noiDung;                 // VARCHAR(1000)

    @Column(name = "thoi_gian")
    private LocalDateTime thoiGian;         // TIMESTAMP

    // FK dạng Long
    @Column(name = "ho_khau_id")
    private Long hoKhauId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ho_khau_id", insertable = false, updatable = false)
    private HoKhau hoKhau;

    @Column(name = "nhan_khau_id")
    private Long nhanKhauId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_khau_id", insertable = false, updatable = false)
    private NhanKhau nhanKhau;

    @Column(name = "nguoi_thuc_hien")
    private String nguoiThucHien;

    @PrePersist
    void onCreate() {
        if (thoiGian == null) thoiGian = LocalDateTime.now();
    }
}
