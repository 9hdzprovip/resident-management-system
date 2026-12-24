package com.example.quanlydancu.payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Dự phòng khi IPN không tới: định kỳ hỏi VNPAY các giao dịch còn chờ. */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
@Slf4j
public class DoiSoatJob {

    private final ThanhToanOnlineService service;

    @Scheduled(initialDelayString = "PT2M", fixedDelayString = "PT5M")
    public void chay() {
        for (String ma : service.maDangCho()) {
            try {
                service.kiemTra(ma);
            } catch (RuntimeException e) {
                log.error("Đối soát giao dịch {} lỗi", ma, e);
            }
        }
    }
}
