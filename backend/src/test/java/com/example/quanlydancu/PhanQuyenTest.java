package com.example.quanlydancu;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;

class PhanQuyenTest extends IntegrationTest {

    @ParameterizedTest
    @CsvSource({
            "GET,    /api/tai-khoan,           ADMIN",
            "DELETE, /api/tai-khoan/999,       ADMIN",
            "GET,    /api/ho-khau,             ADMIN TOTRUONG KETOAN",
            "DELETE, /api/ho-khau/999,         ADMIN TOTRUONG",
            "GET,    /api/nhan-khau,           ADMIN TOTRUONG KETOAN",
            "DELETE, /api/nhan-khau/999,       ADMIN TOTRUONG",
            "GET,    /api/dot-thu-phi,         ADMIN TOTRUONG KETOAN",
            "DELETE, /api/dot-thu-phi/999,     ADMIN",
            "GET,    /api/thu-phi-ho-khau,     ADMIN TOTRUONG KETOAN",
            "DELETE, /api/thu-phi-ho-khau/999, ADMIN KETOAN",
            "GET,    /api/bien-dong,           ADMIN TOTRUONG KETOAN",
    })
    void chiVaiTroDuocPhepMoiGoiDuoc(String method, String url, String duocPhep) throws Exception {
        for (String vaiTro : new String[]{"ADMIN", "TOTRUONG", "KETOAN"}) {
            int status = goi(vaiTro, HttpMethod.valueOf(method), url, null).andReturn().getResponse().getStatus();
            assertThat(status == 403).as("%s %s với %s trả %d", method, url, vaiTro, status)
                    .isEqualTo(!duocPhep.contains(vaiTro));
        }
    }
}
