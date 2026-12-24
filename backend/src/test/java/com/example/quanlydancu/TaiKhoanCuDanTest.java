package com.example.quanlydancu;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TaiKhoanCuDanTest extends IntegrationTest {

    private String capMatKhau(long hoId) throws Exception {
        JsonNode kq = doc(post("/api/ho-khau/" + hoId + "/tai-khoan", null).andExpect(status().isOk()));
        return kq.get("matKhauTam").asText();
    }

    private ResultActions dangNhap(String ten, String matKhau) throws Exception {
        return goi(null, HttpMethod.POST, "/api/auth/login", Map.of("username", ten, "password", matKhau));
    }

    private ResultActions doiMatKhau(String token, String cu, String moi) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.post("/api/auth/doi-mat-khau")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("matKhauCu", cu, "matKhauMoi", moi))));
    }

    @Test
    void capTaiKhoanRoiDoiMatKhau() throws Exception {
        String tam = capMatKhau(taoHo("HK1"));
        String token = doc(dangNhap("HK1", tam).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CU_DAN"))
                .andExpect(jsonPath("$.phaiDoiMatKhau").value(true))).get("token").asText();

        doiMatKhau(token, "sai-mat-khau", "mat-khau-moi").andExpect(status().isBadRequest());
        doiMatKhau(token, tam, tam).andExpect(status().isBadRequest());
        doiMatKhau(token, tam, "12345").andExpect(status().isBadRequest());
        doiMatKhau(token, tam, "ậ".repeat(30)).andExpect(status().isBadRequest());
        doiMatKhau(token, tam, "mat-khau-moi").andExpect(status().isNoContent());

        dangNhap("HK1", tam).andExpect(status().isBadRequest());
        dangNhap("HK1", "mat-khau-moi").andExpect(status().isOk())
                .andExpect(jsonPath("$.phaiDoiMatKhau").value(false));
    }

    @Test
    void chuaDangNhapThiKhongDoiDuocMatKhau() throws Exception {
        goi(null, HttpMethod.POST, "/api/auth/doi-mat-khau", Map.of("matKhauCu", "a", "matKhauMoi", "123456"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void capLaiThiMatKhauCuHetHieuLuc() throws Exception {
        long ho = taoHo("HK1");
        String lan1 = capMatKhau(ho);
        String lan2 = capMatKhau(ho);

        dangNhap("HK1", lan1).andExpect(status().isBadRequest());
        dangNhap("HK1", lan2).andExpect(status().isOk()).andExpect(jsonPath("$.phaiDoiMatKhau").value(true));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tai_khoan WHERE ho_khau_id = ?", Long.class, ho)).isEqualTo(1);
    }

    @Test
    void xoaHoThiXoaTaiKhoan() throws Exception {
        long ho = taoHo("HK1");
        String cu = capMatKhau(ho);
        delete("/api/ho-khau/" + ho).andExpect(status().isNoContent());
        dangNhap("HK1", cu).andExpect(status().isBadRequest());
        post("/api/ho-khau/" + ho + "/tai-khoan", null).andExpect(status().isNotFound());

        String moi = capMatKhau(taoHo("HK1"));
        dangNhap("HK1", cu).andExpect(status().isBadRequest());
        dangNhap("HK1", moi).andExpect(status().isOk());
    }

    @Test
    void soHoKhauTrungTenCanBoThiKhongCap() throws Exception {
        post("/api/ho-khau/" + taoHo("ketoan") + "/tai-khoan", null).andExpect(status().isUnprocessableEntity());
        assertThat(jdbc.queryForObject("SELECT vai_tro FROM tai_khoan WHERE ten_dang_nhap = 'ketoan'", String.class))
                .isEqualTo("KETOAN");
    }

    @Test
    void cuDanPhaiGanVoiHo() throws Exception {
        post("/api/tai-khoan", Map.of("username", "abc", "password", "123456", "role", "CU_DAN"))
                .andExpect(status().isBadRequest());
        assertThatThrownBy(() -> jdbc.update("INSERT INTO tai_khoan(ten_dang_nhap, vai_tro) VALUES ('abc', 'CU_DAN')"))
                .isInstanceOf(DataIntegrityViolationException.class);
        long ho = taoHo("HK1");
        assertThatThrownBy(() -> jdbc.update("UPDATE tai_khoan SET ho_khau_id = ? WHERE ten_dang_nhap = 'admin'", ho))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
