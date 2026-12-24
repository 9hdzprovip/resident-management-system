package com.example.quanlydancu.dto.response;

/**
 * @param email nơi nhận thông báo, null nếu chưa đăng ký
 * @param coGuiEmail máy chủ có cấu hình gửi email hay không
 */
public record CuDanHoDto(String soHoKhau, String tenChuHo, String diaChi, String email, boolean coGuiEmail) {}
