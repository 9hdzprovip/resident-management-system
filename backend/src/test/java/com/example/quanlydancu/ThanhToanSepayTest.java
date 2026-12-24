package com.example.quanlydancu;

import com.example.quanlydancu.payment.ThanhToanOnlineService;
import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Chạy với kênh SEPAY, API của SePay do một máy chủ HTTP nhỏ trong test đóng vai. */
class ThanhToanSepayTest extends IntegrationTest {

    private static final HttpServer SEPAY = moSepayGia();
    private static final List<String> DON_DA_HUY = new CopyOnWriteArrayList<>();
    private static volatile String trangThaiDon;
    private static volatile String soTienDon;
    private static volatile Runnable truocKhiTraLoi;

    @Autowired ThanhToanOnlineService service;

    private long ho;
    private long dot;

    private static HttpServer moSepayGia() {
        try {
            HttpServer s = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            s.setExecutor(Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r);
                t.setDaemon(true);
                return t;
            }));
            s.createContext("/order/detail/", ex -> {
                Runnable viec = truocKhiTraLoi;
                truocKhiTraLoi = null;
                if (viec != null) {
                    viec.run();
                }
                String ma = ex.getRequestURI().getPath().substring("/order/detail/".length());
                byte[] b = """
                        {"data":{"order_id":"O1","order_invoice_number":"%s","order_status":"%s","order_amount":"%s",
                         "transactions":[{"payment_method":"BANK_TRANSFER","transaction_date":"2026-01-02 03:04:05"}]}}
                        """.formatted(ma, trangThaiDon, soTienDon).getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "application/json");
                ex.sendResponseHeaders(trangThaiDon == null ? 500 : 200, b.length);
                ex.getResponseBody().write(b);
                ex.close();
            });
            s.createContext("/order/cancel", ex -> {
                DON_DA_HUY.add(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                ex.sendResponseHeaders(200, -1);
                ex.close();
            });
            s.start();
            return s;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void cauHinh(DynamicPropertyRegistry r) {
        r.add("app.kenh-online", () -> "SEPAY");
        r.add("app.sepay.merchant-id", () -> "SP-TEST");
        r.add("app.sepay.secret-key", () -> "bi-mat");
        r.add("app.sepay.api-url", () -> "http://localhost:" + SEPAY.getAddress().getPort());
    }

    @BeforeEach
    void chuanBi() throws Exception {
        trangThaiDon = "AUTHENTICATION_NOT_NEEDED";
        soTienDon = "6000.00";
        truocKhiTraLoi = null;
        DON_DA_HUY.clear();
        ho = taoHo("HK1");
        taoNguoi(ho);
        dot = taoDotBatBuoc();
    }

    private JsonNode tao() throws Exception {
        return doc(post("/api/thanh-toan/online", Map.of("hoKhauId", ho, "dotThuPhiId", dot)).andExpect(status().isOk()));
    }

    private ResultActions ipn(String ma) throws Exception {
        return goi(null, HttpMethod.POST, "/api/thanh-toan/sepay/ipn", Map.of("notification_type", "ORDER_PAID",
                "order", Map.of("order_invoice_number", ma, "order_status", "CAPTURED", "order_amount", "6000.00")));
    }

    private String trangThaiKhoan() {
        return jdbc.queryForObject("SELECT trang_thai FROM thu_phi_ho_khau", String.class);
    }

    @Test
    void taoFormVaGachNoKhiSepayXacNhan() throws Exception {
        JsonNode gd = tao();
        String ma = gd.get("maGiaoDich").asText();
        assertThat(gd.get("truong").get("order_invoice_number").asText()).isEqualTo(ma);
        assertThat(gd.get("truong").get("success_url").asText()).endsWith("/thanh-toan/ket-qua?ma=" + ma);

        trangThaiDon = "CAPTURED";
        ipn(ma).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        ipn(ma).andExpect(status().isOk());
        assertThat(trangThaiKhoan()).isEqualTo("DA_NOP");

        String nay = LocalDate.now().toString();
        get("/api/doi-soat?tuNgay=" + nay + "&denNgay=" + nay).andExpect(jsonPath("$.tongOnline").value(6000.0))
                .andExpect(jsonPath("$.giaoDich[0].kenh").value("SEPAY"));
    }

    @Test
    void ipnGiaMaoHoacSaiSoTienThiKhongGachNo() throws Exception {
        String ma = tao().get("maGiaoDich").asText();
        ipn(ma).andExpect(status().isServiceUnavailable());
        trangThaiDon = null; // SePay lỗi
        ipn(ma).andExpect(status().isServiceUnavailable());
        trangThaiDon = "CAPTURED";
        soTienDon = "100";
        ipn(ma).andExpect(status().isServiceUnavailable());
        assertThat(trangThaiKhoan()).isEqualTo("CHUA_NOP");
        ipn("khong-co").andExpect(status().isOk());
    }

    @Test
    void khongCoIpnThiHoiLaiVanGachNo() throws Exception {
        String ma = tao().get("maGiaoDich").asText();
        post("/api/thanh-toan/" + ma + "/kiem-tra", null).andExpect(jsonPath("$.trangThai").value("CHO"));
        trangThaiDon = "CAPTURED";
        post("/api/thanh-toan/" + ma + "/kiem-tra", null).andExpect(jsonPath("$.trangThai").value("THANH_CONG"))
                .andExpect(jsonPath("$.trangThaiKhoan").value("DA_NOP"));
    }

    @Test
    void quaHanThiHuyDonNhungTienToiMuonVanGhiNhan() throws Exception {
        String ma = tao().get("maGiaoDich").asText();
        jdbc.update("UPDATE giao_dich_thanh_toan SET ngay_tao = ngay_tao - INTERVAL '1 hour'");
        post("/api/thanh-toan/" + ma + "/kiem-tra", null).andExpect(jsonPath("$.trangThai").value("THAT_BAI"));
        assertThat(DON_DA_HUY).singleElement().asString().contains(ma);

        trangThaiDon = "CAPTURED";
        ipn(ma).andExpect(status().isOk());
        assertThat(trangThaiKhoan()).isEqualTo("DA_NOP");
    }

    /** Trang kết quả đang chờ SePay trả lời thì IPN tới và gạch nợ xong trước. */
    @Test
    void ipnTrungLucTrangKetQuaDangHoiThiKhongThanhNopThua() throws Exception {
        String ma = tao().get("maGiaoDich").asText();
        trangThaiDon = "CAPTURED";
        truocKhiTraLoi = () -> service.nhanBaoSepay(ma);
        post("/api/thanh-toan/" + ma + "/kiem-tra", null).andExpect(jsonPath("$.trangThai").value("THANH_CONG"))
                .andExpect(jsonPath("$.trangThaiKhoan").value("DA_NOP"));
        assertThat(trangThaiKhoan()).isEqualTo("DA_NOP");
    }
}
