package com.example.quanlydancu.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Chạy mỗi giờ thay vì đúng nửa đêm, để máy chủ tắt qua đêm thì hôm sau vẫn xử lý bù. */
@Component
@RequiredArgsConstructor
@Slf4j
public class HetHanCuTruJob {

    private final NhanKhauService service;

    @Scheduled(initialDelayString = "PT3M", fixedDelayString = "PT1H")
    public void chay() {
        int soNguoi = service.xuLyHetHan(LocalDate.now());
        if (soNguoi > 0) {
            log.info("{} người hết hạn tạm trú, tạm vắng", soNguoi);
        }
    }
}
