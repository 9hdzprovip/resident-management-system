package com.example.quanlydancu.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Che số CMND/CCCD. Chỉ người sửa được nhân khẩu mới xem số đầy đủ, vai trò khác chỉ thấy 3 số cuối. */
final class Cccd {

    private Cccd() {}

    static String che(String so) {
        return so == null ? null : so.replaceAll(".(?=.{3})", "*");
    }

    static boolean duocXemDayDu() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ADMIN") || a.getAuthority().equals("TOTRUONG"));
    }

    static String theoVaiTro(String so) {
        return duocXemDayDu() ? so : che(so);
    }
}
