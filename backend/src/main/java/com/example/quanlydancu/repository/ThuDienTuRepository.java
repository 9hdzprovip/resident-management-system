package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.entity.ThuDienTu;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ThuDienTuRepository extends JpaRepository<ThuDienTu, Long> {

    List<ThuDienTu> findTop50ByTrangThaiAndGuiSauLessThanEqualOrderByIdAsc(ThuDienTu.TrangThai trangThai, LocalDateTime luc);

    /** Lần nộp thành công tạo từ {@code tu} trở đi, của hộ có email, chưa có thư. */
    @Query("""
            SELECT g FROM GiaoDichThanhToan g JOIN FETCH g.thuPhi t
            WHERE g.trangThai = 'THANH_CONG' AND g.ngayTao >= :tu
              AND EXISTS (SELECT k.id FROM TaiKhoan k WHERE k.hoKhauId = t.hoKhau.id AND k.email IS NOT NULL)
              AND NOT EXISTS (SELECT e.id FROM ThuDienTu e WHERE e.giaoDichId = g.id)
            """)
    List<GiaoDichThanhToan> canGuiBienLai(LocalDateTime tu);

    /** Khoản chưa nộp sắp tới hạn, của hộ có email, chưa nhắc lần nào và không có giao dịch đang chờ kết quả. */
    @Query("""
            SELECT t FROM ThuPhiHoKhau t JOIN t.dotThuPhi d
            WHERE t.trangThai = 'CHUA_NOP' AND t.tongPhi > 0 AND t.hoKhau.ngayXoa IS NULL
              AND d.loai = 'BAT_BUOC' AND d.ngayKetThuc BETWEEN :tu AND :den
              AND EXISTS (SELECT k.id FROM TaiKhoan k WHERE k.hoKhauId = t.hoKhau.id AND k.email IS NOT NULL)
              AND NOT EXISTS (SELECT g.id FROM GiaoDichThanhToan g WHERE g.thuPhi = t AND g.trangThai = 'CHO')
              AND NOT EXISTS (SELECT e.id FROM ThuDienTu e WHERE e.thuPhiId = t.id AND e.loai = 'NHAC_HAN')
            """)
    List<ThuPhiHoKhau> canNhacHan(LocalDate tu, LocalDate den);
}
