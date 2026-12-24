package com.example.quanlydancu.service;

import com.example.quanlydancu.dto.request.DoiMatKhauRequestDto;
import com.example.quanlydancu.dto.request.LoginRequestDto;
import com.example.quanlydancu.dto.request.RegisterRequestDto;
import com.example.quanlydancu.dto.response.LoginResponseDto;
import com.example.quanlydancu.entity.TaiKhoan;
import com.example.quanlydancu.exception.BadRequestException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.repository.TaiKhoanRepository;
import com.example.quanlydancu.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final TaiKhoanRepository repo;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    // New DTO-based register method
    public String register(RegisterRequestDto dto) {
        // Check if username already exists
        if (repo.findByTenDangNhap(dto.getUsername()).isPresent()) {
            throw new BadRequestException("Tên đăng nhập đã tồn tại");
        }
        
        // Check if email already exists
        if (dto.getEmail() != null && !dto.getEmail().isEmpty()) {
            if (repo.existsByEmail(dto.getEmail())) {
                throw new BadRequestException("Email đã tồn tại");
            }
        }

        TaiKhoan tk = TaiKhoan.builder()
                .tenDangNhap(dto.getUsername())
                .matKhau(encoder.encode(dto.getPassword()))
                .vaiTro(dto.getRole())
                .hoTen(dto.getHoTen())
                .email(dto.getEmail())
                .ngayTao(LocalDateTime.now())
                .build();
        
        repo.save(tk);
        return "Đăng ký thành công!";
    }

    // New DTO-based login method
    public LoginResponseDto login(LoginRequestDto dto) {
        Optional<TaiKhoan> acc = repo.findByTenDangNhap(dto.getUsername());
        if (acc.isEmpty() || !encoder.matches(dto.getPassword(), acc.get().getMatKhau())) {
            throw new BadRequestException("Sai tên đăng nhập hoặc mật khẩu");
        }
        
        TaiKhoan user = acc.get();
        String token = jwtUtil.generateToken(user.getTenDangNhap(), user.getVaiTro(), user.getId());
        
        return LoginResponseDto.builder()
                .token(token)
                .username(user.getTenDangNhap())
                .role(user.getVaiTro())
                .phaiDoiMatKhau(user.isPhaiDoiMatKhau())
                .build();
    }

    @Transactional
    public void doiMatKhau(DoiMatKhauRequestDto dto, String tenDangNhap) {
        TaiKhoan tk = repo.findByTenDangNhap(tenDangNhap)
                .orElseThrow(() -> new NotFoundException("Tài khoản không còn tồn tại"));
        if (!encoder.matches(dto.getMatKhauCu(), tk.getMatKhau())) {
            throw new BadRequestException("Mật khẩu cũ không đúng");
        }
        if (dto.getMatKhauMoi().equals(dto.getMatKhauCu())) {
            throw new BadRequestException("Mật khẩu mới phải khác mật khẩu cũ");
        }
        // BCrypt chỉ nhận tối đa 72 byte, chữ có dấu chiếm 2-3 byte
        if (dto.getMatKhauMoi().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Mật khẩu mới quá dài");
        }
        tk.setMatKhau(encoder.encode(dto.getMatKhauMoi()));
        tk.setPhaiDoiMatKhau(false);
    }
}
