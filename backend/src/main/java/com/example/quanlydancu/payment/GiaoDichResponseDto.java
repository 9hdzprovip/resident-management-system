package com.example.quanlydancu.payment;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import com.example.quanlydancu.enums.TrangThaiThuPhi;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record GiaoDichResponseDto(Long id, String maGiaoDich, KenhThanhToan kenh, BigDecimal soTien,
                                  TrangThaiGiaoDich trangThai, LocalDateTime ngayTao, LocalDateTime ngayThanhToan,
                                  String maPhanHoi, String nganHang, String maGiaoDichNgoai, String nguoiThucHien,
                                  String soHoKhau, String tenChuHo, String tenDot, Long dotThuPhiId,
                                  TrangThaiThuPhi trangThaiKhoan) {

    static GiaoDichResponseDto tu(GiaoDichThanhToan g) {
        ThuPhiHoKhau t = g.getThuPhi();
        return new GiaoDichResponseDto(g.getId(), g.getMaGiaoDich(), g.getKenh(), g.getSoTien(), g.getTrangThai(),
                g.getNgayTao(), g.getNgayThanhToan(), g.getMaPhanHoi(), g.getMaNganHang(), g.getMaGiaoDichNgoai(),
                g.getNguoiThucHien(), t.getHoKhau().getSoHoKhau(), t.getHoKhau().getTenChuHo(),
                t.getDotThuPhi().getTenDot(), t.getDotThuPhi().getId(), t.getTrangThai());
    }
}
