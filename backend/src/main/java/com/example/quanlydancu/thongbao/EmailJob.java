package com.example.quanlydancu.thongbao;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailJob {

    private final EmailService service;

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1M")
    public void chay() {
        if (!service.dangBat()) {
            return;
        }
        LocalDateTime luc = LocalDateTime.now();
        service.xepHang(luc);
        for (Long id : service.dangCho(luc)) {
            try {
                service.gui(id, luc);
            } catch (RuntimeException e) {
                log.error("Xử lý email id={} lỗi", id, e);
            }
        }
    }
}
