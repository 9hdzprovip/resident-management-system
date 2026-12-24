package com.example.quanlydancu;

import com.example.quanlydancu.security.JwtUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Chạy cả ứng dụng trên PostgreSQL thật (Testcontainers), dữ liệu được dọn trước mỗi test. */
@SpringBootTest(properties = {
        "app.jwt.secret=a2hvYS1jaGktZHVuZy1jaG8tdGVzdC1raG9uZy1kdW5nLXRoYXQtMTIzNDU2",
        "app.admin.password=mat-khau-test",
        "app.kenh-online=VNPAY",
        "app.vnpay.gia-lap=true"})
@AutoConfigureMockMvc
public abstract class IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected JwtUtil jwtUtil;

    private int soThuTu;

    @BeforeEach
    void donDuLieu() {
        String bang = String.join(", ", jdbc.queryForList(
                "SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history'",
                String.class));
        jdbc.execute("TRUNCATE " + bang + " RESTART IDENTITY CASCADE");
        for (String vaiTro : new String[]{"ADMIN", "TOTRUONG", "KETOAN"}) {
            jdbc.update("INSERT INTO tai_khoan(ten_dang_nhap, mat_khau, vai_tro) VALUES (?, 'x', ?)",
                    vaiTro.toLowerCase(), vaiTro);
        }
        soThuTu = 0;
    }

    /** Gọi API với vai trò cho trước; {@code vaiTro = null} là chưa đăng nhập. */
    protected ResultActions goi(String vaiTro, HttpMethod method, String url, Object body) throws Exception {
        return goiToken(vaiTro == null ? null : jwtUtil.generateToken(vaiTro.toLowerCase(), vaiTro, null),
                method, url, body);
    }

    protected ResultActions goiToken(String token, HttpMethod method, String url, Object body) throws Exception {
        MockHttpServletRequestBuilder req = request(method, url).characterEncoding(StandardCharsets.UTF_8);
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(req);
    }

    protected ResultActions get(String url) throws Exception {
        return goi("ADMIN", HttpMethod.GET, url, null);
    }

    protected ResultActions post(String url, Object body) throws Exception {
        return goi("ADMIN", HttpMethod.POST, url, body);
    }

    protected ResultActions put(String url, Object body) throws Exception {
        return goi("ADMIN", HttpMethod.PUT, url, body);
    }

    protected ResultActions delete(String url) throws Exception {
        return goi("ADMIN", HttpMethod.DELETE, url, null);
    }

    protected JsonNode doc(ResultActions kq) throws Exception {
        return json.readTree(kq.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    // ---- Dữ liệu mẫu ----

    protected long taoHo(String soHoKhau) throws Exception {
        return doc(post("/api/ho-khau", Map.of("soHoKhau", soHoKhau, "tenChuHo", "Chủ " + soHoKhau, "diaChi", "Hà Nội"))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    /** Cấp tài khoản cư dân cho hộ, trả về mật khẩu tạm. */
    protected String capMatKhau(long hoId) throws Exception {
        return doc(post("/api/ho-khau/" + hoId + "/tai-khoan", null).andExpect(status().isOk()))
                .get("matKhauTam").asText();
    }

    protected ResultActions dangNhap(String ten, String matKhau) throws Exception {
        return goi(null, HttpMethod.POST, "/api/auth/login", Map.of("username", ten, "password", matKhau));
    }

    protected ResultActions doiMatKhau(String token, String cu, String moi) throws Exception {
        return goiToken(token, HttpMethod.POST, "/api/auth/doi-mat-khau", Map.of("matKhauCu", cu, "matKhauMoi", moi));
    }

    /** Cấp tài khoản, đăng nhập và đổi mật khẩu tạm, trả về token dùng được ngay. */
    protected String tokenCuDan(long hoId, String soHoKhau) throws Exception {
        String tam = capMatKhau(hoId);
        String token = doc(dangNhap(soHoKhau, tam).andExpect(status().isOk())).get("token").asText();
        doiMatKhau(token, tam, "mat-khau-moi").andExpect(status().isNoContent());
        return token;
    }

    protected Map<String, Object> nguoiLon(long hoKhauId) {
        Map<String, Object> m = new HashMap<>();
        m.put("hoTen", "Nguyễn Văn " + (++soThuTu));
        m.put("ngaySinh", "1990-05-15");
        m.put("gioiTinh", "Nam");
        m.put("danToc", "Kinh");
        m.put("quocTich", "Việt Nam");
        m.put("queQuan", "Hà Nội");
        m.put("cmndCccd", String.format("%012d", soThuTu));
        m.put("ngayCap", "2020-01-15");
        m.put("noiCap", "CA Hà Nội");
        m.put("hoKhauId", hoKhauId);
        return m;
    }

    protected long taoNguoi(long hoKhauId) throws Exception {
        return doc(post("/api/nhan-khau", nguoiLon(hoKhauId)).andExpect(status().isCreated())).get("id").asLong();
    }

    /** Đợt bắt buộc 6.000đ/người/tháng, gói gọn trong tháng hiện tại. */
    protected long taoDotBatBuoc() throws Exception {
        return taoDot("BAT_BUOC", 6000);
    }

    protected long taoDot(String loai, int dinhMuc) throws Exception {
        LocalDate nay = LocalDate.now();
        return doc(post("/api/dot-thu-phi", Map.of("tenDot", "Đợt " + loai, "loai", loai, "dinhMuc", dinhMuc,
                "ngayBatDau", nay.withDayOfMonth(1).toString(),
                "ngayKetThuc", nay.withDayOfMonth(nay.lengthOfMonth()).toString()))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    protected ResultActions thu(long hoKhauId, long dotId) throws Exception {
        return post("/api/thu-phi-ho-khau",
                Map.of("hoKhauId", hoKhauId, "dotThuPhiId", dotId, "ngayThu", LocalDate.now().toString()));
    }
}
