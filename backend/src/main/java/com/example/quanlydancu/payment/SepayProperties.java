package com.example.quanlydancu.payment;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.sepay")
public record SepayProperties(String merchantId, String secretKey, String checkoutUrl, String apiUrl,
                              String returnUrl) {}
