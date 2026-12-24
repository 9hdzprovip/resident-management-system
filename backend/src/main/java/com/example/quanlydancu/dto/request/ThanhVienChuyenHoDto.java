package com.example.quanlydancu.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Người được chuyển sang hộ khác khi tách hoặc nhập hộ, kèm quan hệ với chủ hộ ở hộ mới. */
public record ThanhVienChuyenHoDto(
        @NotNull(message = "Thiếu nhân khẩu") Long nhanKhauId,
        @NotBlank(message = "Quan hệ với chủ hộ không được để trống") String quanHeChuHo) {}
