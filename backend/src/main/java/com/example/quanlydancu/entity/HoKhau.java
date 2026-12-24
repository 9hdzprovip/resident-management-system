package com.example.quanlydancu.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ho_khau")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class HoKhau {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private String soHoKhau;

    private String tenChuHo;
    private String diaChi;
    private LocalDate ngayTao;

    /** Khác null nghĩa là đã xoá mềm. */
    private LocalDateTime ngayXoa;
}
