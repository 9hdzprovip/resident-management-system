package com.example.quanlydancu.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Kết quả một giao dịch do cổng thanh toán báo về. {@code ngayThanhToan} null thì lấy giờ hiện tại. */
public record KetQuaGiaoDich(String maGiaoDich, BigDecimal soTien, boolean thanhCong, String maPhanHoi,
                             String nganHang, String maGiaoDichNgoai, LocalDateTime ngayThanhToan) {}
