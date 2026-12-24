package com.example.quanlydancu;

import com.example.quanlydancu.config.AdminBootstrap;
import com.example.quanlydancu.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;

import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BaoMatTest extends IntegrationTest {

    @Autowired AdminBootstrap adminBootstrap;

    @Test
    void khongTuDangKyDuocTaiKhoan() throws Exception {
        var body = Map.of("username", "hacker", "password", "123456", "role", "ADMIN");
        goi(null, HttpMethod.POST, "/api/auth/register", body).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tai_khoan WHERE ten_dang_nhap = 'hacker'", Long.class)).isZero();
    }

    @Test
    void vaiTroLaBiTuChoi() throws Exception {
        post("/api/tai-khoan", Map.of("username", "abc", "password", "123456", "role", "TRUM"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.role").exists());
    }

    @Test
    void thieuHoacSaiTokenTra401() throws Exception {
        goi(null, HttpMethod.GET, "/api/ho-khau", null).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(MockMvcRequestBuilders.get("/api/ho-khau").header("Authorization", "Bearer x.y.z")).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenHetHanTra401() throws Exception {
        String cu = new JwtUtil("a2hvYS1jaGktZHVuZy1jaG8tdGVzdC1raG9uZy1kdW5nLXRoYXQtMTIzNDU2", Duration.ofSeconds(-60))
                .generateToken("admin", "ADMIN", null);
        mvc.perform(MockMvcRequestBuilders.get("/api/ho-khau").header("Authorization", "Bearer " + cu)).andExpect(status().isUnauthorized());
    }

    @Test
    void thieuKhoaJwtThiKhongKhoiDong() {
        assertThatThrownBy(() -> new JwtUtil("", Duration.ofHours(1))).hasMessageContaining("JWT_SECRET");
    }

    @Test
    void taoAdminDauTienMotLanRoiDangNhapDuoc() throws Exception {
        jdbc.update("DELETE FROM tai_khoan");
        adminBootstrap.run(null);
        adminBootstrap.run(null);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tai_khoan", Long.class)).isEqualTo(1);
        goi(null, HttpMethod.POST, "/api/auth/login", Map.of("username", "admin", "password", "mat-khau-test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
    }
}
