package com.example.quanlydancu.payment;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** Cổng thanh toán SePay: tạo form thanh toán có chữ ký, hỏi trạng thái đơn hàng, huỷ đơn. */
@Component
@Slf4j
public class SepayGateway implements CongThanhToan {

    private static final DateTimeFormatter DINH_DANG = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SepayProperties cauHinh;
    private final RestClient http;

    public SepayGateway(SepayProperties cauHinh, RestClient.Builder http) {
        this.cauHinh = cauHinh;
        this.http = http
                .defaultHeaders(h -> h.setBasicAuth(cauHinh.merchantId(), cauHinh.secretKey(), StandardCharsets.UTF_8))
                .defaultHeader(HttpHeaders.USER_AGENT, "merchant-backend/1.0")
                .build();
    }

    @Override
    public KenhThanhToan kenh() {
        return KenhThanhToan.SEPAY;
    }

    @Override
    public boolean daCauHinh() {
        return !cauHinh.merchantId().isBlank() && !cauHinh.secretKey().isBlank();
    }

    @Override
    public TrangThanhToan taoTrang(GiaoDichThanhToan gd, String ip) {
        String quayVe = cauHinh.returnUrl() + "?ma=" + gd.getMaGiaoDich();
        Map<String, String> p = new LinkedHashMap<>(); // thứ tự này là thứ tự ký, theo tài liệu của SePay
        p.put("order_amount", gd.getSoTien().setScale(0, RoundingMode.UNNECESSARY).toPlainString());
        p.put("merchant", cauHinh.merchantId());
        p.put("currency", "VND");
        p.put("operation", "PURCHASE");
        p.put("order_description", "Thu phi khoan " + gd.getThuPhi().getId());
        p.put("order_invoice_number", gd.getMaGiaoDich());
        p.put("success_url", quayVe);
        p.put("error_url", quayVe + "&dung=1");
        p.put("cancel_url", quayVe + "&dung=1");
        p.put("signature", ky(p));
        return new TrangThanhToan(cauHinh.checkoutUrl(), p);
    }

    @Override
    public KetQuaTruyVan truyVan(GiaoDichThanhToan gd) {
        JsonNode don;
        try {
            JsonNode r = http.get().uri(cauHinh.apiUrl() + "/order/detail/{ma}", gd.getMaGiaoDich())
                    .retrieve().body(JsonNode.class);
            don = r == null ? null : r.path("data");
        } catch (HttpClientErrorException.NotFound e) { // người dùng chưa từng mở trang thanh toán
            return KetQuaTruyVan.cua(KetQuaTruyVan.Loai.CHUA_XONG);
        } catch (RestClientException e) {
            log.warn("Không truy vấn được SePay cho {}: {}", gd.getMaGiaoDich(), e.getMessage());
            return KetQuaTruyVan.cua(KetQuaTruyVan.Loai.KHONG_RO);
        }
        if (don == null || !gd.getMaGiaoDich().equals(don.path("order_invoice_number").asText())) {
            log.warn("Kết quả truy vấn SePay cho {} không dùng được", gd.getMaGiaoDich());
            return KetQuaTruyVan.cua(KetQuaTruyVan.Loai.KHONG_RO);
        }
        String trangThai = don.path("order_status").asText();
        return switch (trangThai) {
            case "CAPTURED" -> ketQua(KetQuaTruyVan.Loai.THANH_CONG, gd, don, trangThai);
            case "CANCELLED" -> ketQua(KetQuaTruyVan.Loai.THAT_BAI, gd, don, trangThai);
            case "AUTHENTICATION_NOT_NEEDED" -> KetQuaTruyVan.cua(KetQuaTruyVan.Loai.CHUA_XONG);
            default -> {
                log.warn("SePay trả trạng thái lạ cho {}: {}", gd.getMaGiaoDich(), trangThai);
                yield KetQuaTruyVan.cua(KetQuaTruyVan.Loai.KHONG_RO);
            }
        };
    }

    /** Đơn của SePay không tự hết hạn theo giờ của ta. Huỷ lỗi thì thôi: tiền tới muộn vẫn được IPN ghi nhận. */
    @Override
    public void huy(GiaoDichThanhToan gd) {
        try {
            http.post().uri(cauHinh.apiUrl() + "/order/cancel").contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("order_invoice_number", gd.getMaGiaoDich())).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Không huỷ được đơn SePay {}: {}", gd.getMaGiaoDich(), e.getMessage());
        }
    }

    private static KetQuaTruyVan ketQua(KetQuaTruyVan.Loai loai, GiaoDichThanhToan gd, JsonNode don, String trangThai) {
        JsonNode gdNgoai = don.path("transactions").path(0);
        return new KetQuaTruyVan(loai, new KetQuaGiaoDich(gd.getMaGiaoDich(), soTien(don.path("order_amount").asText()),
                loai == KetQuaTruyVan.Loai.THANH_CONG, trangThai, gdNgoai.path("payment_method").asText(null),
                don.path("order_id").asText(null), thoiDiem(gdNgoai.path("transaction_date").asText())));
    }

    private static BigDecimal soTien(String s) {
        try {
            return new BigDecimal(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDateTime thoiDiem(String s) {
        try {
            return LocalDateTime.parse(s, DINH_DANG);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private String ky(Map<String, String> p) {
        String chuoi = p.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(","));
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(cauHinh.secretKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getEncoder().encodeToString(mac.doFinal(chuoi.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
