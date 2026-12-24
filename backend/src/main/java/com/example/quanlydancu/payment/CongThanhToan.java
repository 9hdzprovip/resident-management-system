package com.example.quanlydancu.payment;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.enums.KenhThanhToan;

import java.util.Map;

/** Một cổng thanh toán online. Cổng dùng để tạo giao dịch mới chọn bằng {@code app.kenh-online}. */
public interface CongThanhToan {

    /**
     * Trang để chuyển trình duyệt sang.
     *
     * @param truong null thì mở thẳng {@code url}; khác null thì phải gửi các trường này bằng form POST
     */
    record TrangThanhToan(String url, Map<String, String> truong) {}

    KenhThanhToan kenh();

    boolean daCauHinh();

    TrangThanhToan taoTrang(GiaoDichThanhToan gd, String ip);

    /** Hỏi cổng kết quả giao dịch. Lỗi mạng hoặc câu trả lời không tin được thì trả KHONG_RO. */
    KetQuaTruyVan truyVan(GiaoDichThanhToan gd);

    /** Gọi khi giao dịch quá hạn, để người dùng không trả được nữa. Cổng tự hết hạn thì không cần làm gì. */
    default void huy(GiaoDichThanhToan gd) {}
}
