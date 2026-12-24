package com.example.quanlydancu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CheCccdTest extends IntegrationTest {

    private static final String SO = "001090123456";
    private static final String DA_CHE = "*********456";

    private long ho;
    private long nguoi;

    @BeforeEach
    void taoNguoiCoCccd() throws Exception {
        ho = taoHo("HK1");
        var m = nguoiLon(ho);
        m.put("cmndCccd", SO);
        nguoi = doc(post("/api/nhan-khau", m).andExpect(status().isCreated())).get("id").asLong();
    }

    private String xem(String vaiTro, String url) throws Exception {
        return goi(vaiTro, HttpMethod.GET, url, null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void keToanChiThayBaSoCuoiOMoiApi() throws Exception {
        for (String url : new String[]{"/api/nhan-khau", "/api/nhan-khau/" + nguoi, "/api/nhan-khau/search?q=Nguyễn",
                "/api/ho-khau", "/api/ho-khau/" + ho}) {
            assertThat(xem("KETOAN", url)).as(url).contains(DA_CHE).doesNotContain(SO);
            assertThat(xem("TOTRUONG", url)).as(url).contains(SO);
            assertThat(xem("ADMIN", url)).as(url).contains(SO);
        }
    }

    @Test
    void keToanKhongDoDuocCccdBangTimKiem() throws Exception {
        goi("KETOAN", HttpMethod.GET, "/api/nhan-khau/search?q=0010901", null).andExpect(jsonPath("$.length()").value(0));
        goi("TOTRUONG", HttpMethod.GET, "/api/nhan-khau/search?q=0010901", null).andExpect(jsonPath("$.length()").value(1));
    }
}
