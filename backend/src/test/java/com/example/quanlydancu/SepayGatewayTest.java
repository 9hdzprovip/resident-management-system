package com.example.quanlydancu;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.payment.KetQuaTruyVan.Loai;
import com.example.quanlydancu.payment.SepayGateway;
import com.example.quanlydancu.payment.SepayProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SepayGatewayTest {

    private final RestClient.Builder http = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(http).build();
    private final SepayGateway gateway = new SepayGateway(
            new SepayProperties("SP-TEST", "bi-mat", "https://pay", "https://api/v1", "https://web/kq"), http);
    private final GiaoDichThanhToan gd = GiaoDichThanhToan.builder()
            .thuPhi(ThuPhiHoKhau.builder().id(1L).build())
            .maGiaoDich("1T99").soTien(new BigDecimal("6000.00")).build();

    /** Chữ ký mẫu tính bằng openssl theo cách ghép trường trong tài liệu SePay, độc lập với code. */
    @Test
    void kyFormThanhToan() {
        var trang = gateway.taoTrang(gd, "127.0.0.1");
        assertThat(trang.url()).isEqualTo("https://pay");
        assertThat(trang.truong()).containsEntry("order_amount", "6000")
                .containsEntry("order_invoice_number", "1T99")
                .containsEntry("signature", "fIWZ0PDwTeuUxg32QyNWoobVzNYBR9RBlyVnBo5E9Yw=");
    }

    private Loai truyVan(ResponseCreator traLoi) {
        server.reset();
        server.expect(requestTo("https://api/v1/order/detail/1T99"))
                .andExpect(header("Authorization", "Basic U1AtVEVTVDpiaS1tYXQ=")).andRespond(traLoi);
        return gateway.truyVan(gd).loai();
    }

    private static ResponseCreator don(String ma, String trangThai) {
        return withSuccess("""
                {"data":{"order_id":"O1","order_invoice_number":"%s","order_status":"%s","order_amount":"6000.00",
                 "transactions":[{"payment_method":"BANK_TRANSFER","transaction_date":"2026-01-02 03:04:05"}]}}
                """.formatted(ma, trangThai), MediaType.APPLICATION_JSON);
    }

    @Test
    void docTrangThaiDon() {
        assertThat(truyVan(don("1T99", "CAPTURED"))).isEqualTo(Loai.THANH_CONG);
        assertThat(truyVan(don("1T99", "CANCELLED"))).isEqualTo(Loai.THAT_BAI);
        assertThat(truyVan(don("1T99", "AUTHENTICATION_NOT_NEEDED"))).isEqualTo(Loai.CHUA_XONG);
        assertThat(truyVan(withStatus(HttpStatus.NOT_FOUND))).as("chưa mở trang thanh toán").isEqualTo(Loai.CHUA_XONG);
    }

    @Test
    void khongTinCauTraLoiLa() {
        assertThat(truyVan(don("KHAC", "CAPTURED"))).isEqualTo(Loai.KHONG_RO);
        assertThat(truyVan(don("1T99", "GI_DO"))).isEqualTo(Loai.KHONG_RO);
        assertThat(truyVan(withServerError())).isEqualTo(Loai.KHONG_RO);
        assertThat(truyVan(withStatus(HttpStatus.UNAUTHORIZED))).isEqualTo(Loai.KHONG_RO);
        assertThat(truyVan(withSuccess("{}", MediaType.APPLICATION_JSON))).isEqualTo(Loai.KHONG_RO);
    }

    @Test
    void docChiTietDonDaTra() {
        server.expect(requestTo("https://api/v1/order/detail/1T99")).andRespond(don("1T99", "CAPTURED"));
        var kq = gateway.truyVan(gd).chiTiet();
        assertThat(kq.soTien()).isEqualByComparingTo("6000");
        assertThat(kq.maGiaoDichNgoai()).isEqualTo("O1");
        assertThat(kq.ngayThanhToan()).isEqualTo(LocalDateTime.of(2026, 1, 2, 3, 4, 5));
    }
}
