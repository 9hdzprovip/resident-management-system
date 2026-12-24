package com.example.quanlydancu;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PhanQuyenTest extends IntegrationTest {

    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping;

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
            "POST,   /api/ho-khau/999/tai-khoan, ADMIN",
            "GET,    /api/cu-dan/ho,           CU_DAN",
            "GET,    /api/cu-dan/khoan-thu,    CU_DAN",
            "GET,    /api/cu-dan/khoan-thu/999/bien-lai, CU_DAN",
            "GET,    /api/nhap-lieu/mau,       ADMIN TOTRUONG",
            "GET,    /api/bao-cao/ho-khau,     ADMIN TOTRUONG KETOAN",
            "GET,    /api/bao-cao/cong-no,     ADMIN TOTRUONG KETOAN",
            "GET,    /api/bao-cao/so-thu?tuNgay=2026-01-01&denNgay=2026-01-31, ADMIN KETOAN",
            "GET,    /api/thu-phi-ho-khau/999/bien-lai, ADMIN KETOAN",
            "POST,   /api/cu-dan/khoan-thu/999/thanh-toan, CU_DAN",
            "POST,   /api/cu-dan/giao-dich/999/kiem-tra,   CU_DAN",
    })
    void chiVaiTroDuocPhepMoiGoiDuoc(String method, String url, String duocPhep) throws Exception {
        for (String vaiTro : new String[]{"ADMIN", "TOTRUONG", "KETOAN", "CU_DAN"}) {
            int status = goi(vaiTro, HttpMethod.valueOf(method), url, null).andReturn().getResponse().getStatus();
            assertThat(status == 403).as("%s %s với %s trả %d", method, url, vaiTro, status)
                    .isEqualTo(!duocPhep.contains(vaiTro));
        }
    }

    /** API mới quên khai báo vai trò, hoặc mở nhầm cho cư dân, sẽ làm test này đỏ. */
    @Test
    void cuDanKhongVaoDuocApiCuaCanBo() {
        Set<String> khongCanVaiTro = Set.of("/api/auth/login", "/api/auth/doi-mat-khau",
                "/api/thanh-toan/vnpay/ipn", "/api/thanh-toan/sepay/ipn", "/api/gia-lap-vnpay", "/api/gia-lap-vnpay/ket-qua");
        handlerMapping.getHandlerMethods().forEach((mapping, handler) -> {
            for (String url : mapping.getPatternValues()) {
                if (!url.startsWith("/api/") || url.startsWith("/api/cu-dan/") || khongCanVaiTro.contains(url)) {
                    continue;
                }
                PreAuthorize quyen = handler.getMethodAnnotation(PreAuthorize.class);
                assertThat(quyen).as("%s thiếu @PreAuthorize", mapping).isNotNull();
                assertThat(quyen.value()).as("%s", mapping).contains("Authority(").doesNotContain("CU_DAN");
            }
        });
    }
}
