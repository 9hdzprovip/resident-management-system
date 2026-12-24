package com.example.quanlydancu.payment;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** @param giaLap dùng trang giả lập trong ứng dụng thay cho VNPAY, chỉ để thử trên máy */
@ConfigurationProperties("app.vnpay")
public record VnpayProperties(String tmnCode, String hashSecret, String payUrl, String apiUrl,
                              String returnUrl, boolean giaLap) {

    public VnpayProperties {
        if (giaLap) {
            tmnCode = "GIALAP";
            hashSecret = "khoa-gia-lap";
        }
    }

    public boolean daCauHinh() {
        return !tmnCode.isBlank() && !hashSecret.isBlank();
    }
}
