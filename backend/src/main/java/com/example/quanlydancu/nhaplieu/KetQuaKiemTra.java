package com.example.quanlydancu.nhaplieu;

import java.util.List;

/** Kết quả đọc thử file, chưa ghi gì vào DB. Chỉ nhập được khi {@code loi} rỗng. */
public record KetQuaKiemTra(int soHoMoi, int soNguoi, List<Ho> ho, List<Loi> loi) {

    /** @param daCo hộ đã có trong hệ thống, chỉ thêm người */
    public record Ho(String soHoKhau, String tenChuHo, String diaChi, int soNguoi, boolean daCo) {}

    /** @param cot null nếu lỗi thuộc về cả dòng */
    public record Loi(String sheet, int dong, String cot, String noiDung) {}
}
