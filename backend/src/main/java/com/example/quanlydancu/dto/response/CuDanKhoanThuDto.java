package com.example.quanlydancu.dto.response;

import com.example.quanlydancu.entity.DotThuPhi;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.TrangThaiThuPhi;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Không có ghiChu: đó là ghi chú nội bộ của cán bộ.
 *
 * @param maGiaoDichCho giao dịch online đang chờ kết quả, null nếu không có
 */
public record CuDanKhoanThuDto(Long id, String tenDot, LocalDate ngayBatDau, LocalDate ngayKetThuc,
                               Integer soNguoi, BigDecimal soTien, TrangThaiThuPhi trangThai, LocalDate ngayNop,
                               String maGiaoDichCho) {

    public static CuDanKhoanThuDto tu(ThuPhiHoKhau t, String maGiaoDichCho) {
        DotThuPhi dot = t.getDotThuPhi();
        return new CuDanKhoanThuDto(t.getId(), dot.getTenDot(), dot.getNgayBatDau(), dot.getNgayKetThuc(),
                t.getSoNguoi(), t.getTongPhi(), t.getTrangThai(), t.getNgayThu(), maGiaoDichCho);
    }
}
