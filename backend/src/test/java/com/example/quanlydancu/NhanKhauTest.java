package com.example.quanlydancu;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NhanKhauTest extends IntegrationTest {

    private int soNguoiTinhPhi(long ho, long dot) throws Exception {
        return doc(get("/api/thu-phi-ho-khau/calculate?hoKhauId=" + ho + "&dotThuPhiId=" + dot)).get("memberCount").asInt();
    }

    private Map<String, String> tuNgay(int bd, int kt) {
        LocalDate nay = LocalDate.now();
        return Map.of("ngayBatDau", nay.plusDays(bd).toString(), "ngayKetThuc", nay.plusDays(kt).toString(), "lyDo", "Về quê");
    }

    @Test
    void nguoiDaKhaiTuKhongBiTinhPhi() throws Exception {
        long ho = taoHo("HK1");
        taoNguoi(ho);
        long mat = taoNguoi(ho);
        long dot = taoDotBatBuoc();
        assertThat(soNguoiTinhPhi(ho, dot)).isEqualTo(2);

        put("/api/nhan-khau/" + mat + "/khaitu", Map.of("lyDo", "Tuổi già")).andExpect(status().isOk());

        assertThat(soNguoiTinhPhi(ho, dot)).isEqualTo(1);
    }

    @Test
    void tamVangChiDuocTruTrongThoiGianVang() throws Exception {
        long ho = taoHo("HK1");
        long a = taoNguoi(ho);
        long b = taoNguoi(ho);
        long dot = taoDotBatBuoc();

        put("/api/nhan-khau/" + a + "/tamvang", tuNgay(30, 60)).andExpect(status().isOk());
        assertThat(soNguoiTinhPhi(ho, dot)).as("chưa tới ngày vắng").isEqualTo(2);

        put("/api/nhan-khau/" + b + "/tamvang", tuNgay(0, 60)).andExpect(status().isOk());
        assertThat(soNguoiTinhPhi(ho, dot)).as("đang vắng").isEqualTo(1);
    }

    @Test
    void khongSuaThanhCccdCuaNguoiKhac() throws Exception {
        long ho = taoHo("HK1");
        var nguoi1 = nguoiLon(ho);
        post("/api/nhan-khau", nguoi1).andExpect(status().isCreated());
        long id2 = taoNguoi(ho);

        put("/api/nhan-khau/" + id2, Map.of("cmndCccd", nguoi1.get("cmndCccd")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Căn cước công dân đã tồn tại"));
        assertThatThrownBy(() -> jdbc.update("UPDATE nhan_khau SET cmnd_cccd = ? WHERE id = ?", nguoi1.get("cmndCccd"), id2))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void chuyenSangHoKhongTonTaiTra404() throws Exception {
        long id = taoNguoi(taoHo("HK1"));
        put("/api/nhan-khau/" + id, Map.of("hoKhauId", 999)).andExpect(status().isNotFound());
    }

    @Test
    void nhatKyGhiNguoiThucHien() throws Exception {
        goi("TOTRUONG", org.springframework.http.HttpMethod.POST, "/api/ho-khau",
                Map.of("soHoKhau", "HK9", "tenChuHo", "A", "diaChi", "B")).andExpect(status().isCreated());
        get("/api/bien-dong").andExpect(jsonPath("$.duLieu[0].nguoiThucHien").value("totruong"));
    }

    @Test
    void loiCuaClientKhongTra500() throws Exception {
        get("/api/thu-phi-ho-khau/overview").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("dotThuPhiId")));
        get("/api/nhan-khau/abc").andExpect(status().isBadRequest());
        get("/api/khong-co").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(not(containsString("static resource"))));
    }
}
