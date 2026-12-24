package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.TaiKhoan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TaiKhoanRepository extends JpaRepository<TaiKhoan, Long> {
    Optional<TaiKhoan> findByTenDangNhap(String tenDangNhap);
    Optional<TaiKhoan> findByHoKhauId(Long hoKhauId);
    void deleteByHoKhauId(Long hoKhauId);
    
    boolean existsByVaiTro(String vaiTro);

    // Kiểm tra email có tồn tại không (trả về boolean để tránh lỗi unique result)
    boolean existsByEmail(String email);
}
