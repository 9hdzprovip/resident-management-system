package com.example.quanlydancu.thongbao;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * @param host máy chủ SMTP; để trống là tắt hẳn việc gửi email
 * @param from địa chỉ gửi đi
 * @param webUrl địa chỉ web để người nhận bấm vào, không có dấu / ở cuối
 */
@ConfigurationProperties("app.email")
public record EmailProperties(String host, String from, String webUrl) {

    public boolean bat() {
        return StringUtils.hasText(host) && StringUtils.hasText(from);
    }
}
