package com.example.quanlydancu.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @param email chuỗi rỗng là thôi nhận thông báo */
public record EmailCuDanRequestDto(
        @NotNull(message = "Thiếu email")
        @Email(regexp = "|[^@\\s]+@[^@\\s]+\\.[^@\\s]+", message = "Email không hợp lệ")
        @Size(max = 255, message = "Email quá dài") String email) {}
