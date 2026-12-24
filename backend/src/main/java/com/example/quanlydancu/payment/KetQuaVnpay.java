package com.example.quanlydancu.payment;

import java.util.Map;

/** Kết quả một giao dịch do VNPAY báo về, từ IPN hoặc querydr. {@code soTien} đã nhân 100. */
public record KetQuaVnpay(String maGiaoDich, String soTien, boolean thanhCong, String maPhanHoi,
                          String nganHang, String maGiaoDichVnpay, String ngayThanhToan) {

    static KetQuaVnpay tuThamSo(Map<String, String> p) {
        String ma = p.get("vnp_ResponseCode");
        return new KetQuaVnpay(p.get("vnp_TxnRef"), p.get("vnp_Amount"),
                "00".equals(ma) && "00".equals(p.get("vnp_TransactionStatus")),
                ma, p.get("vnp_BankCode"), p.get("vnp_TransactionNo"), p.get("vnp_PayDate"));
    }
}
