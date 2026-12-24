package com.example.quanlydancu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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

    @Test
    void nhatKyKhongGhiSoDayDu() throws Exception {
        put("/api/nhan-khau/" + nguoi, Map.of("cmndCccd", "001090999888")).andExpect(status().isOk())
                .andExpect(jsonPath("$.cmndCccd").value("001090999888"));

        assertThat(xem("ADMIN", "/api/bien-dong"))
                .contains("Cập nhật CMND/CCCD: '" + DA_CHE + "' → '*********888'")
                .doesNotContain(SO).doesNotContain("001090999888");
    }

    @Test
    void loiTrungCuaDatabaseKhongKemSoCccd() throws Exception {
        long khac = taoNguoi(ho);
        assertThatThrownBy(() -> jdbc.update("UPDATE nhan_khau SET cmnd_cccd = ? WHERE id = ?", SO, khac))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("uq_nhan_khau_cccd")
                .hasMessageNotContaining(SO);
    }

    @Test
    void migrationCheNhatKyCu() throws Exception {
        jdbc.update("INSERT INTO bien_dong(loai, noi_dung) VALUES ('THAY_DOI_THONG_TIN', ?), ('THAY_DOI_THONG_TIN', ?)",
                "Cập nhật CMND/CCCD: '" + SO + "' → '123456789'", "Cập nhật ghi chú: '' → 'Số nhà 12345'");

        jdbc.execute(new ClassPathResource("db/migration/V9__che_cccd_trong_nhat_ky.sql")
                .getContentAsString(StandardCharsets.UTF_8));

        assertThat(jdbc.queryForList("SELECT noi_dung FROM bien_dong WHERE noi_dung LIKE 'Cập nhật%'", String.class))
                .containsExactlyInAnyOrder("Cập nhật CMND/CCCD: '" + DA_CHE + "' → '******789'",
                        "Cập nhật ghi chú: '' → 'Số nhà 12345'");
    }
}
