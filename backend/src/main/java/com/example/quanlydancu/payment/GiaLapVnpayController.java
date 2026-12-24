package com.example.quanlydancu.payment;

import com.example.quanlydancu.exception.BadRequestException;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.HtmlUtils;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;

/**
 * Đóng vai VNPAY khi chưa có tài khoản sandbox: hiện trang chọn kết quả, gửi IPN có chữ ký rồi quay về ReturnURL.
 * Ai mở được trang này đều tự xác nhận được thanh toán, nên chỉ bật trên máy cá nhân.
 */
@RestController
@RequestMapping(GiaLapVnpayController.DUONG_DAN)
@ConditionalOnProperty("app.vnpay.gia-lap")
@RequiredArgsConstructor
@Hidden
public class GiaLapVnpayController {

    static final String DUONG_DAN = "/api/gia-lap-vnpay";

    private final VnpayProperties cauHinh;
    private final VnpayGateway vnpay;
    private final ThanhToanController thanhToan;

    @GetMapping(produces = MediaType.TEXT_HTML_VALUE + ";charset=UTF-8")
    public String trang(@RequestParam Map<String, String> p) {
        kiemTraChuKy(p);
        String soTien = String.format("%,d", Long.parseLong(p.get("vnp_Amount")) / 100);
        String thamSo = HtmlUtils.htmlEscape(vnpay.chuoiDaKy(boChuKy(p)));
        return """
                <!doctype html><html lang="vi"><meta name="viewport" content="width=device-width">
                <title>VNPAY giả lập</title>
                <body style="font-family:sans-serif;max-width:420px;margin:60px auto;text-align:center">
                <h2>VNPAY giả lập</h2><p>Mã giao dịch %s</p><h1>%s đ</h1>
                <p><a href="%4$s/ket-qua?ma=00&amp;%3$s">Thanh toán thành công</a></p>
                <p><a href="%4$s/ket-qua?ma=51&amp;%3$s">Không đủ số dư</a></p>
                <p><a href="%4$s/ket-qua?ma=24&amp;%3$s">Khách huỷ giao dịch</a></p></body></html>
                """.formatted(HtmlUtils.htmlEscape(p.get("vnp_TxnRef")), soTien, thamSo, DUONG_DAN);
    }

    @GetMapping("/ket-qua")
    public ResponseEntity<Void> ketQua(@RequestParam String ma, @RequestParam Map<String, String> p) {
        kiemTraChuKy(p);
        Map<String, String> kq = new TreeMap<>();
        kq.put("vnp_TmnCode", cauHinh.tmnCode());
        kq.put("vnp_TxnRef", p.get("vnp_TxnRef"));
        kq.put("vnp_Amount", p.get("vnp_Amount"));
        kq.put("vnp_OrderInfo", p.get("vnp_OrderInfo"));
        kq.put("vnp_ResponseCode", ma);
        kq.put("vnp_TransactionStatus", ma.equals("00") ? "00" : "02");
        kq.put("vnp_BankCode", "NCB");
        kq.put("vnp_TransactionNo", String.valueOf(System.currentTimeMillis()));
        kq.put("vnp_PayDate", LocalDateTime.now(VnpayGateway.GIO_VN).format(VnpayGateway.DINH_DANG));
        String daKy = vnpay.chuoiDaKy(kq);
        kq.put("vnp_SecureHash", daKy.substring(daKy.lastIndexOf('=') + 1));
        thanhToan.xuLyIpn(kq);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(cauHinh.returnUrl() + "?" + daKy)).build();
    }

    private void kiemTraChuKy(Map<String, String> p) {
        if (!vnpay.chuKyHopLe(p)) {
            throw new BadRequestException("Sai chữ ký");
        }
    }

    private static Map<String, String> boChuKy(Map<String, String> p) {
        Map<String, String> m = new TreeMap<>(p);
        m.remove("vnp_SecureHash");
        return m;
    }
}
