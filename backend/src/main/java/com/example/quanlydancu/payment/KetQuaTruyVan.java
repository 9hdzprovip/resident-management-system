package com.example.quanlydancu.payment;

public record KetQuaTruyVan(Loai loai, KetQuaGiaoDich chiTiet) {

    public enum Loai { THANH_CONG, THAT_BAI, CHUA_XONG, KHONG_RO }

    static KetQuaTruyVan cua(Loai loai) {
        return new KetQuaTruyVan(loai, null);
    }
}
