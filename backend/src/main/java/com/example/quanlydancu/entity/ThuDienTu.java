package com.example.quanlydancu.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Một email cần gửi. Không lưu địa chỉ: lúc gửi mới đọc từ tài khoản cư dân của hộ. */
@Entity
@Table(name = "thu_dien_tu")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ThuDienTu {

    public enum Loai { BIEN_LAI, NHAC_HAN }

    /** BO_QUA: tới lúc gửi thì không còn cần nữa, ví dụ hộ đã nộp hoặc đã bỏ email. */
    public enum TrangThai { CHO, DA_GUI, BO_QUA, LOI }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Loai loai;

    private Long thuPhiId;

    /** Chỉ có ở BIEN_LAI. */
    private Long giaoDichId;

    @Enumerated(EnumType.STRING)
    private TrangThai trangThai;

    private int soLanThu;
    private LocalDateTime guiSau;
    private LocalDateTime ngayTao;
    private LocalDateTime ngayGui;
}
