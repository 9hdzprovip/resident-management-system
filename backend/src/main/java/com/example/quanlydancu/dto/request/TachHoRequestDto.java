package com.example.quanlydancu.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Tách một số thành viên ra lập hộ mới. Đúng một người trong {@code thanhVien} có quan hệ "Chủ hộ". */
public record TachHoRequestDto(
        @NotBlank(message = "Số hộ khẩu mới không được để trống") String soHoKhau,
        @NotBlank(message = "Địa chỉ không được để trống") String diaChi,
        @NotEmpty(message = "Chọn ít nhất một người để tách") List<@NotNull @Valid ThanhVienChuyenHoDto> thanhVien) {}
