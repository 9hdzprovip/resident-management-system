package com.example.quanlydancu;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class KhoanPhaiThuTest extends IntegrationTest {

    @Test
    void phatHanhChotSoTienVaGoiLaiKhongTaoTrung() throws Exception {
        long ho1 = taoHo("HK1");
        taoNguoi(ho1);
        long ho2 = taoHo("HK2");
        taoNguoi(ho2);
        taoHo("HK3-khong-co-nguoi");
        long dot = taoDotBatBuoc();

        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(jsonPath("$.soKhoanDaTao").value(2));
        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(jsonPath("$.soKhoanDaTao").value(0));

        taoNguoi(ho1); // thêm người sau khi chốt không làm đổi số tiền
        get("/api/thu-phi-ho-khau/calculate?hoKhauId=" + ho1 + "&dotThuPhiId=" + dot)
                .andExpect(jsonPath("$.totalFee").value(6000.0));
        thu(ho1, dot).andExpect(status().isCreated()).andExpect(jsonPath("$.tongPhi").value(6000.0));

        get("/api/thu-phi-ho-khau/overview?dotThuPhiId=" + dot)
                .andExpect(jsonPath("$.households.length()").value(3))
                .andExpect(jsonPath("$.tongHo").value(2)) // hộ không có người thì không phải nộp
                .andExpect(jsonPath("$.soHoDaNop").value(1))
                .andExpect(jsonPath("$.soHoChuaNop").value(1))
                .andExpect(jsonPath("$.tongDuKien").value(12000.0))
                .andExpect(jsonPath("$.tongDaThu").value(6000.0));
    }

    @Test
    void xoaKhoanThuGiuLaiGiaoDichVaThuLaiDuoc() throws Exception {
        long ho = taoHo("HK1");
        taoNguoi(ho);
        long dot = taoDotBatBuoc();
        long khoan = doc(thu(ho, dot)).get("id").asLong();

        delete("/api/thu-phi-ho-khau/" + khoan).andExpect(status().isOk());
        delete("/api/thu-phi-ho-khau/" + khoan).andExpect(status().isNotFound());
        get("/api/thu-phi-ho-khau").andExpect(jsonPath("$.length()").value(0));
        assertThat(jdbc.queryForList("SELECT trang_thai FROM giao_dich_thanh_toan", String.class)).containsExactly("DA_HUY");

        thu(ho, dot).andExpect(status().isCreated());
    }

    @Test
    void xoaDuocDotDaPhatHanhNhungChuaAiNop() throws Exception {
        taoNguoi(taoHo("HK1"));
        long dot = taoDotBatBuoc();
        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(status().isOk());
        delete("/api/dot-thu-phi/" + dot).andExpect(status().isOk());
    }

    @Test
    void phatHanhChiChoBatBuocVaDungQuyen() throws Exception {
        post("/api/dot-thu-phi/" + taoDot("TU_NGUYEN", 0) + "/phat-hanh", null).andExpect(status().isUnprocessableEntity());
        goi("TOTRUONG", HttpMethod.POST, "/api/dot-thu-phi/1/phat-hanh", null).andExpect(status().isForbidden());
    }
}
