package com.example.quanlydancu.config;

import com.example.quanlydancu.entity.TaiKhoan;
import com.example.quanlydancu.repository.TaiKhoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Tạo tài khoản ADMIN đầu tiên khi hệ thống chưa có ADMIN nào. */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrap implements ApplicationRunner {

    private final TaiKhoanRepository repo;

    @Value("${app.admin.username}")
    private String username;

    @Value("${app.admin.password}")
    private String password;

    @Override
    public void run(ApplicationArguments args) {
        if (repo.existsByVaiTro("ADMIN")) {
            return;
        }
        if (password.isBlank()) {
            log.warn("Chưa có tài khoản ADMIN. Đặt ADMIN_PASSWORD rồi khởi động lại để tạo.");
            return;
        }
        repo.save(TaiKhoan.builder()
                .tenDangNhap(username)
                .matKhau(new BCryptPasswordEncoder().encode(password))
                .vaiTro("ADMIN")
                .ngayTao(LocalDateTime.now())
                .build());
        log.info("Đã tạo tài khoản ADMIN '{}'", username);
    }
}
