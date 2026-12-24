package com.example.quanlydancu;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TinhPhiTest extends IntegrationTest {

    @Test
    void batBuocBangSoNguoiNhanDinhMucNhanSoThang() throws Exception {
        long ho = taoHo("HK1");
        taoNguoi(ho);
        taoNguoi(ho);
        long dot = doc(post("/api/dot-thu-phi", Map.of("tenDot", "Quý", "loai", "BAT_BUOC", "dinhMuc", 6000,
                "ngayBatDau", "2025-01-15", "ngayKetThuc", "2025-03-02"))).get("id").asLong();

        get("/api/thu-phi-ho-khau/calculate?hoKhauId=" + ho + "&dotThuPhiId=" + dot)
                .andExpect(jsonPath("$.soThang").value(3))
                .andExpect(jsonPath("$.memberCount").value(2))
                .andExpect(jsonPath("$.totalFee").value(36000.0));
    }

    @Test
    void khongThuHaiLanTrongMotDot() throws Exception {
        long ho = taoHo("HK1");
        taoNguoi(ho);
        long dot = taoDotBatBuoc();
        thu(ho, dot).andExpect(status().isCreated()).andExpect(jsonPath("$.tongPhi").value(6000.0));
        thu(ho, dot).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString("Đã tồn tại")));
    }
}
