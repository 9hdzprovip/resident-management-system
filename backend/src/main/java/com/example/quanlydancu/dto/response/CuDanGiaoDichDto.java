package com.example.quanlydancu.dto.response;

import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.payment.GiaoDichResponseDto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Không có nguoiThucHien: giao dịch có thể do cán bộ tạo hộ. */
public record CuDanGiaoDichDto(String maGiaoDich, BigDecimal soTien, TrangThaiGiaoDich trangThai,
                               LocalDateTime ngayTao, LocalDateTime ngayThanhToan, String maPhanHoi, String nganHang,
                               String maGiaoDichNgoai, String soHoKhau, String tenChuHo, String tenDot,
                               TrangThaiThuPhi trangThaiKhoan) {

    public static CuDanGiaoDichDto tu(GiaoDichResponseDto g) {
        return new CuDanGiaoDichDto(g.maGiaoDich(), g.soTien(), g.trangThai(), g.ngayTao(), g.ngayThanhToan(),
                g.maPhanHoi(), g.nganHang(), g.maGiaoDichNgoai(), g.soHoKhau(), g.tenChuHo(), g.tenDot(),
                g.trangThaiKhoan());
    }
}
