package com.example.quanlydancu;

import com.example.quanlydancu.payment.ThanhToanOnlineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ThanhToanVnpayTest extends IntegrationTest {

    @Autowired ThanhToanOnlineService service;

    private long ho;
    private long dot;

    @BeforeEach
    void chuanBi() throws Exception {
        ho = taoHo("HK1");
        taoNguoi(ho);
        dot = taoDotBatBuoc();
    }

    private String taoGiaoDich() throws Exception {
        return doc(post("/api/thanh-toan/online", Map.of("hoKhauId", ho, "dotThuPhiId", dot)).andExpect(status().isOk()))
                .get("maGiaoDich").asText();
    }

    private URI ipnUrl(String ma, String soTien, String ketQua) throws Exception {
        Map<String, String> p = new TreeMap<>(Map.of("vnp_TxnRef", ma, "vnp_Amount", soTien, "vnp_ResponseCode", ketQua,
                "vnp_TransactionStatus", ketQua, "vnp_BankCode", "NCB", "vnp_PayDate", "20260102030405",
                "vnp_OrderInfo", "Thu phi"));
        String chuoi = p.entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII))
                .collect(Collectors.joining("&"));
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec("khoa-gia-lap".getBytes(), "HmacSHA512"));
        return URI.create("/api/thanh-toan/vnpay/ipn?" + chuoi + "&vnp_SecureHash="
                + HexFormat.of().formatHex(mac.doFinal(chuoi.getBytes())));
    }

    /** MockMvc không đổi dấu + thành dấu cách như Tomcat, nên gửi dạng %20. */
    private static MockHttpServletRequestBuilder mo(URI url) {
        return MockMvcRequestBuilders.get(URI.create(url.toString().replace("+", "%20")));
    }

    private String ipn(URI url) throws Exception {
        return doc(mvc.perform(mo(url)).andExpect(status().isOk())).get("RspCode").asText();
    }

    private String trangThaiKhoan() {
        return jdbc.queryForObject("SELECT trang_thai FROM thu_phi_ho_khau", String.class);
    }

    @Test
    void ipnThanhCongThiGachNo() throws Exception {
        String ma = taoGiaoDich();
        assertThat(trangThaiKhoan()).isEqualTo("CHUA_NOP");
        assertThat(ipn(ipnUrl(ma, "600000", "00"))).isEqualTo("00");
        assertThat(trangThaiKhoan()).isEqualTo("DA_NOP");
        assertThat(jdbc.queryForObject("SELECT ngay_thu FROM thu_phi_ho_khau", LocalDate.class)).isEqualTo("2026-01-02");
    }

    @Test
    void ipnThatBaiThiVanChuaNop() throws Exception {
        assertThat(ipn(ipnUrl(taoGiaoDich(), "600000", "51"))).isEqualTo("00");
        assertThat(trangThaiKhoan()).isEqualTo("CHUA_NOP");
    }

    @Test
    void ipnSaiThiTraDungMaVaKhongDoiGi() throws Exception {
        String ma = taoGiaoDich();
        URI dung = ipnUrl(ma, "600000", "00");
        assertThat(ipn(URI.create(dung.toString().replace("600000", "600001")))).as("sửa URL").isEqualTo("97");
        assertThat(ipn(ipnUrl("khong-co", "600000", "00"))).isEqualTo("01");
        assertThat(ipn(ipnUrl(ma, "100", "00"))).as("sai số tiền").isEqualTo("04");
        assertThat(trangThaiKhoan()).isEqualTo("CHUA_NOP");
    }

    @Test
    void ipnGuiTrungDongThoiChiGachNoMotLan() throws Exception {
        URI url = ipnUrl(taoGiaoDich(), "600000", "00");
        var pool = Executors.newFixedThreadPool(8);
        try {
            Callable<String> goi = () -> ipn(url);
            List<String> ma = pool.invokeAll(IntStream.range(0, 10).mapToObj(i -> goi).toList()).stream()
                    .map(f -> { try { return f.get(); } catch (Exception e) { throw new RuntimeException(e); } }).toList();
            assertThat(ma).containsOnlyOnce("00").contains("02").doesNotContain("99");
        } finally {
            pool.shutdown();
        }
        assertThat(trangThaiKhoan()).isEqualTo("DA_NOP");
    }

    @Test
    void vuaTienMatVuaOnlineThiBaoNopThua() throws Exception {
        String ma = taoGiaoDich();
        thu(ho, dot).andExpect(status().isCreated());
        assertThat(ipn(ipnUrl(ma, "600000", "00"))).isEqualTo("00");
        assertThat(trangThaiKhoan()).isEqualTo("NOP_THUA");

        String nay = LocalDate.now().toString();
        get("/api/doi-soat?tuNgay=" + nay + "&denNgay=" + nay)
                .andExpect(jsonPath("$.tongTienMat").value(6000.0))
                .andExpect(jsonPath("$.tongOnline").value(6000.0))
                .andExpect(jsonPath("$.canXuLy.length()").value(2));
    }

    @Test
    void khongXoaDuocKhoanDangChoHoacDaNopOnline() throws Exception {
        String ma = taoGiaoDich();
        delete("/api/thu-phi-ho-khau/1").andExpect(status().isUnprocessableEntity());
        ipn(ipnUrl(ma, "600000", "00"));
        delete("/api/thu-phi-ho-khau/1").andExpect(status().isUnprocessableEntity());
        post("/api/thanh-toan/online", Map.of("hoKhauId", ho, "dotThuPhiId", dot)).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void giaoDichQuaHanThanhThatBaiNhungBaoThanhCongMuonVanGhiNhan() throws Exception {
        String ma = taoGiaoDich();
        jdbc.update("UPDATE giao_dich_thanh_toan SET ngay_tao = ngay_tao - INTERVAL '1 hour'");
        assertThat(service.maDangCho()).containsExactly(ma);
        post("/api/thanh-toan/" + ma + "/kiem-tra", null).andExpect(jsonPath("$.trangThai").value("THAT_BAI"));
        assertThat(ipn(ipnUrl(ma, "600000", "00"))).isEqualTo("00");
        assertThat(trangThaiKhoan()).isEqualTo("DA_NOP");
    }

    @Test
    void trangGiaLapChayTronLuong() throws Exception {
        String url = doc(post("/api/thanh-toan/online", Map.of("hoKhauId", ho, "dotThuPhiId", dot))).get("url").asText();
        mvc.perform(mo(URI.create(url))).andExpect(status().isOk()).andExpect(content().string(containsString("6,000 đ")));
        URI chon = URI.create(url.replace("/api/gia-lap-vnpay?", "/api/gia-lap-vnpay/ket-qua?ma=00&"));
        String ve = mvc.perform(mo(chon)).andExpect(status().isFound()).andReturn().getResponse().getRedirectedUrl();
        assertThat(UriComponentsBuilder.fromUriString(ve).build().getPath()).isEqualTo("/thanh-toan/ket-qua");
        assertThat(trangThaiKhoan()).isEqualTo("DA_NOP");
    }

    @Test
    void phanQuyen() throws Exception {
        goi("TOTRUONG", HttpMethod.POST, "/api/thanh-toan/online", Map.of("hoKhauId", ho, "dotThuPhiId", dot)).andExpect(status().isForbidden());
        goi("TOTRUONG", HttpMethod.GET, "/api/doi-soat?tuNgay=2026-01-01&denNgay=2026-01-02", null).andExpect(status().isForbidden());
    }
}
