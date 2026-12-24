package com.example.quanlydancu;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class XoaDuLieuTest extends IntegrationTest {

    private long dem(String bang) {
        return jdbc.queryForObject("SELECT count(*) FROM " + bang, Long.class);
    }

    @Test
    void khongXoaDuocDotDaCoKhoanThu() throws Exception {
        long ho = taoHo("HK1");
        taoNguoi(ho);
        long dot = taoDotBatBuoc();
        thu(ho, dot).andExpect(status().isCreated());

        delete("/api/dot-thu-phi/" + dot).andExpect(status().isUnprocessableEntity());
        assertThat(dem("thu_phi_ho_khau")).isEqualTo(1);
        delete("/api/dot-thu-phi/" + taoDotBatBuoc()).andExpect(status().isOk());
    }

    @Test
    void xoaHoVanGiuNhatKyVaLichSuNopTien() throws Exception {
        long ho = taoHo("HK1");
        taoNguoi(ho);
        long dot = taoDotBatBuoc();
        thu(ho, dot).andExpect(status().isCreated());
        long nhatKy = dem("bien_dong");

        delete("/api/ho-khau/" + ho).andExpect(status().isNoContent());

        get("/api/ho-khau").andExpect(jsonPath("$.length()").value(0));
        get("/api/ho-khau/" + ho).andExpect(status().isNotFound());
        get("/api/nhan-khau").andExpect(jsonPath("$.length()").value(0));
        assertThat(dem("bien_dong")).isEqualTo(nhatKy + 1);
        get("/api/thu-phi-ho-khau/overview?dotThuPhiId=" + dot)
                .andExpect(jsonPath("$.tongHo").value(1))
                .andExpect(jsonPath("$.tongDaThu").value(6000.0));
    }

    @Test
    void dungLaiDuocSoHoKhauVaCccdSauKhiXoa() throws Exception {
        long ho = taoHo("HK1");
        var nguoi = nguoiLon(ho);
        long id = doc(post("/api/nhan-khau", nguoi).andExpect(status().isCreated())).get("id").asLong();
        delete("/api/nhan-khau/" + id).andExpect(status().isNoContent());
        post("/api/nhan-khau", nguoi).andExpect(status().isCreated());

        delete("/api/ho-khau/" + ho).andExpect(status().isNoContent());
        taoHo("HK1");
    }
}
