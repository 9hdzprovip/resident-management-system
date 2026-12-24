package com.example.quanlydancu.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;

@Component
public class JwtUtil {

    private final SecretKey key;
    private final Duration thoiHan;

    public JwtUtil(@Value("${app.jwt.secret}") String secret, @Value("${app.jwt.expiration}") Duration thoiHan) {
        if (secret.isBlank()) {
            throw new IllegalStateException("Chưa đặt JWT_SECRET. Tạo khoá bằng: openssl rand -base64 48");
        }
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.thoiHan = thoiHan;
    }

    /** {@code taiKhoanId} để cổng cư dân nhận ra token của tài khoản cũ khi tên đăng nhập được cấp lại. */
    public String generateToken(String username, String role, Long taiKhoanId) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .claim("tk", taiKhoanId)
                .issuedAt(new Date(now))
                .expiration(new Date(now + thoiHan.toMillis()))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
