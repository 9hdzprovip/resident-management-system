package com.example.quanlydancu.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Nhập cả hộ vào hộ {@code hoDichId}. {@code thanhVien} phải có đủ mọi người trong hộ. */
public record NhapHoRequestDto(
        @NotNull(message = "Chọn hộ nhận") Long hoDichId,
        @NotEmpty(message = "Hộ không có nhân khẩu để nhập") List<@NotNull @Valid ThanhVienChuyenHoDto> thanhVien) {}
