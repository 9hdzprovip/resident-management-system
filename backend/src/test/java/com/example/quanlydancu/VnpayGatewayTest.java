package com.example.quanlydancu;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.payment.KetQuaTruyVan;
import com.example.quanlydancu.payment.VnpayGateway;
import com.example.quanlydancu.payment.VnpayProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class VnpayGatewayTest {

    private final RestClient.Builder http = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(http).build();
    private final VnpayGateway gateway = new VnpayGateway(
            new VnpayProperties("TMN", "bi-mat", "http://pay", "http://api", "http://return", false), http);
    private final GiaoDichThanhToan gd = GiaoDichThanhToan.builder()
            .maGiaoDich("1T99").soTien(new BigDecimal("6000.00")).ngayTao(LocalDateTime.of(2026, 1, 2, 3, 4, 5)).build();

    /** Chữ ký mẫu tính bằng openssl, độc lập với code. */
    private Map<String, String> thamSoMau() {
        return new HashMap<>(Map.of("vnp_Amount", "600000", "vnp_OrderInfo", "Thu phi khoan 1",
                "vnp_ResponseCode", "00", "vnp_TxnRef", "1T99", "vnp_SecureHash",
                "45fa1b8029f7d0a0f60296381d9e40c81dbc81e419728290da4e0ef277c758c7679eb0d1b6147db3c42dd905ce12b437058f83bfe3f826079fbacaeeff51c3a7"));
    }

    @Test
    void kiemTraChuKy() {
        assertThat(gateway.chuKyHopLe(thamSoMau())).isTrue();

        var suaTien = thamSoMau();
        suaTien.put("vnp_Amount", "600001");
        assertThat(gateway.chuKyHopLe(suaTien)).isFalse();

        var thieu = thamSoMau();
        thieu.remove("vnp_SecureHash");
        assertThat(gateway.chuKyHopLe(thieu)).isFalse();
    }

    private String traLoi(String trangThai, String khoa) throws Exception {
        String chuoi = "r1|querydr|00|ok|TMN|1T99|600000|NCB|20260102030500|77|01|" + trangThai + "|x||";
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(khoa.getBytes(), "HmacSHA512"));
        return """
                {"vnp_ResponseId":"r1","vnp_Command":"querydr","vnp_ResponseCode":"00","vnp_Message":"ok",
                 "vnp_TmnCode":"TMN","vnp_TxnRef":"1T99","vnp_Amount":"600000","vnp_BankCode":"NCB",
                 "vnp_PayDate":"20260102030500","vnp_TransactionNo":"77","vnp_TransactionType":"01",
                 "vnp_TransactionStatus":"%s","vnp_OrderInfo":"x","vnp_SecureHash":"%s"}
                """.formatted(trangThai, HexFormat.of().formatHex(mac.doFinal(chuoi.getBytes())));
    }

    @Test
    void truyVanThanhCong() throws Exception {
        server.expect(requestTo("http://api")).andRespond(withSuccess(traLoi("00", "bi-mat"), MediaType.APPLICATION_JSON));
        KetQuaTruyVan kq = gateway.truyVan(gd);
        assertThat(kq.loai()).isEqualTo(KetQuaTruyVan.Loai.THANH_CONG);
        assertThat(kq.chiTiet().maGiaoDichNgoai()).isEqualTo("77");
    }

    @Test
    void khongTinCauTraLoiSaiChuKyHoacLoiMang() throws Exception {
        server.expect(requestTo("http://api")).andRespond(withSuccess(traLoi("00", "khoa-khac"), MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://api")).andRespond(withServerError());
        assertThat(gateway.truyVan(gd).loai()).isEqualTo(KetQuaTruyVan.Loai.KHONG_RO);
        assertThat(gateway.truyVan(gd).loai()).isEqualTo(KetQuaTruyVan.Loai.KHONG_RO);
    }

    @Test
    void chuaMoTrangThanhToanThiChuaXong() {
        server.expect(requestTo("http://api")).andRespond(withSuccess("{\"vnp_ResponseCode\":\"91\"}", MediaType.APPLICATION_JSON));
        assertThat(gateway.truyVan(gd).loai()).isEqualTo(KetQuaTruyVan.Loai.CHUA_XONG);
    }
}
