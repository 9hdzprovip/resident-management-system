package com.example.quanlydancu.payment;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Giao tiếp với VNPAY 2.1.0: tạo URL thanh toán, kiểm tra chữ ký, truy vấn giao dịch. */
@Component
@Slf4j
public class VnpayGateway implements CongThanhToan {

    /** VNPAY tính mọi thời điểm theo GMT+7. */
    public static final ZoneId GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    public static final int HET_HAN_PHUT = 15;
    static final DateTimeFormatter DINH_DANG = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final VnpayProperties cauHinh;
    private final RestClient http;

    public VnpayGateway(VnpayProperties cauHinh, RestClient.Builder http) {
        this.cauHinh = cauHinh;
        this.http = http.build();
    }

    @Override
    public KenhThanhToan kenh() {
        return KenhThanhToan.VNPAY;
    }

    @Override
    public boolean daCauHinh() {
        return cauHinh.daCauHinh();
    }

    @Override
    public TrangThanhToan taoTrang(GiaoDichThanhToan gd, String ip) {
        String payUrl = cauHinh.giaLap()
                ? ServletUriComponentsBuilder.fromCurrentContextPath().path(GiaLapVnpayController.DUONG_DAN).toUriString()
                : cauHinh.payUrl();
        Map<String, String> p = new TreeMap<>();
        p.put("vnp_Version", "2.1.0");
        p.put("vnp_Command", "pay");
        p.put("vnp_TmnCode", cauHinh.tmnCode());
        p.put("vnp_Amount", soTienVnpay(gd.getSoTien()));
        p.put("vnp_CurrCode", "VND");
        p.put("vnp_TxnRef", gd.getMaGiaoDich());
        p.put("vnp_OrderInfo", "Thu phi khoan " + gd.getThuPhi().getId());
        p.put("vnp_OrderType", "other");
        p.put("vnp_Locale", "vn");
        p.put("vnp_ReturnUrl", cauHinh.returnUrl());
        p.put("vnp_IpAddr", ip);
        p.put("vnp_CreateDate", gd.getNgayTao().format(DINH_DANG));
        p.put("vnp_ExpireDate", gd.getNgayTao().plusMinutes(HET_HAN_PHUT).format(DINH_DANG));
        return new TrangThanhToan(payUrl + "?" + chuoiDaKy(p), null);
    }

    /** Đọc tham số IPN. Người gọi phải kiểm tra chữ ký trước. */
    static KetQuaGiaoDich docIpn(Map<String, String> p) {
        String ma = p.get("vnp_ResponseCode");
        return new KetQuaGiaoDich(p.get("vnp_TxnRef"), docSoTien(p.get("vnp_Amount")),
                "00".equals(ma) && "00".equals(p.get("vnp_TransactionStatus")),
                ma, p.get("vnp_BankCode"), p.get("vnp_TransactionNo"), docThoiDiem(p.get("vnp_PayDate")));
    }

    private static BigDecimal docSoTien(String s) {
        try {
            return new BigDecimal(s).movePointLeft(2);
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    private static LocalDateTime docThoiDiem(String s) {
        try {
            return LocalDateTime.parse(s, DINH_DANG);
        } catch (DateTimeParseException | NullPointerException e) {
            return null;
        }
    }

    /** Ghép tham số thành query string có vnp_SecureHash ở cuối. */
    String chuoiDaKy(Map<String, String> thamSo) {
        String chuoi = ghep(thamSo);
        return chuoi + "&vnp_SecureHash=" + hmac(chuoi);
    }

    public boolean chuKyHopLe(Map<String, String> thamSo) {
        String chuKy = thamSo.get("vnp_SecureHash");
        if (chuKy == null || !cauHinh.daCauHinh()) {
            return false;
        }
        Map<String, String> p = new TreeMap<>(thamSo);
        p.keySet().removeIf(k -> !k.startsWith("vnp_") || k.equals("vnp_SecureHash") || k.equals("vnp_SecureHashType"));
        return bangNhau(hmac(ghep(p)), chuKy);
    }

    /** Gọi querydr. */
    @Override
    public KetQuaTruyVan truyVan(GiaoDichThanhToan gd) {
        if (cauHinh.giaLap()) {
            return KetQuaTruyVan.cua(KetQuaTruyVan.Loai.CHUA_XONG);
        }
        Map<String, String> p = new LinkedHashMap<>(); // thứ tự này là thứ tự ký
        p.put("vnp_RequestId", UUID.randomUUID().toString().replace("-", ""));
        p.put("vnp_Version", "2.1.0");
        p.put("vnp_Command", "querydr");
        p.put("vnp_TmnCode", cauHinh.tmnCode());
        p.put("vnp_TxnRef", gd.getMaGiaoDich());
        p.put("vnp_TransactionDate", gd.getNgayTao().format(DINH_DANG));
        p.put("vnp_CreateDate", LocalDateTime.now(GIO_VN).format(DINH_DANG));
        p.put("vnp_IpAddr", "127.0.0.1");
        p.put("vnp_OrderInfo", "Truy van " + gd.getMaGiaoDich());
        p.put("vnp_SecureHash", hmac(String.join("|", p.values())));

        JsonNode r;
        try {
            r = http.post().uri(cauHinh.apiUrl()).contentType(MediaType.APPLICATION_JSON).body(p)
                    .retrieve().body(JsonNode.class);
        } catch (RestClientException e) {
            log.warn("Không truy vấn được VNPAY cho {}: {}", gd.getMaGiaoDich(), e.getMessage());
            return KetQuaTruyVan.cua(KetQuaTruyVan.Loai.KHONG_RO);
        }
        if (r == null) {
            return KetQuaTruyVan.cua(KetQuaTruyVan.Loai.KHONG_RO);
        }
        String ma = r.path("vnp_ResponseCode").asText();
        if (ma.equals("91")) { // người dùng chưa từng mở trang thanh toán
            return KetQuaTruyVan.cua(KetQuaTruyVan.Loai.CHUA_XONG);
        }
        String daKy = Stream.of("vnp_ResponseId", "vnp_Command", "vnp_ResponseCode", "vnp_Message", "vnp_TmnCode",
                        "vnp_TxnRef", "vnp_Amount", "vnp_BankCode", "vnp_PayDate", "vnp_TransactionNo",
                        "vnp_TransactionType", "vnp_TransactionStatus", "vnp_OrderInfo", "vnp_PromotionCode",
                        "vnp_PromotionAmount")
                .map(k -> r.path(k).asText("")).collect(Collectors.joining("|"));
        if (!ma.equals("00") || !bangNhau(hmac(daKy), r.path("vnp_SecureHash").asText(""))
                || !gd.getMaGiaoDich().equals(r.path("vnp_TxnRef").asText())) {
            log.warn("Kết quả truy vấn VNPAY cho {} không dùng được, mã {}", gd.getMaGiaoDich(), ma);
            return KetQuaTruyVan.cua(KetQuaTruyVan.Loai.KHONG_RO);
        }
        String trangThai = r.path("vnp_TransactionStatus").asText();
        KetQuaTruyVan.Loai loai = switch (trangThai) {
            case "00" -> KetQuaTruyVan.Loai.THANH_CONG;
            case "01" -> KetQuaTruyVan.Loai.CHUA_XONG;
            case "02" -> KetQuaTruyVan.Loai.THAT_BAI;
            default -> KetQuaTruyVan.Loai.KHONG_RO; // giao dịch đảo, hoàn tiền, nghi ngờ: để kế toán xem
        };
        return new KetQuaTruyVan(loai, new KetQuaGiaoDich(gd.getMaGiaoDich(), docSoTien(r.path("vnp_Amount").asText()),
                loai == KetQuaTruyVan.Loai.THANH_CONG, trangThai, r.path("vnp_BankCode").asText(null),
                r.path("vnp_TransactionNo").asText(null), docThoiDiem(r.path("vnp_PayDate").asText(null))));
    }

    static String soTienVnpay(BigDecimal soTien) {
        return soTien.movePointRight(2).toBigIntegerExact().toString();
    }

    private static String ghep(Map<String, String> thamSo) {
        return new TreeMap<>(thamSo).entrySet().stream()
                .filter(e -> e.getValue() != null && !e.getValue().isEmpty())
                .map(e -> maHoa(e.getKey()) + "=" + maHoa(e.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String maHoa(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private String hmac(String duLieu) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(cauHinh.hashSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return HexFormat.of().formatHex(mac.doFinal(duLieu.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean bangNhau(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }
}
