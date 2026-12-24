package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.LoaiThuPhi;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/** Khoản đã huỷ (DA_HUY) vẫn nằm trong bảng, nên các truy vấn liệt kê phải loại trạng thái này. */
public interface ThuPhiHoKhauRepository extends JpaRepository<ThuPhiHoKhau, Long> {
    List<ThuPhiHoKhau> findByTrangThaiNot(TrangThaiThuPhi trangThai);
    List<ThuPhiHoKhau> findByHoKhauIdAndTrangThaiNot(Long hoKhauId, TrangThaiThuPhi trangThai);
    List<ThuPhiHoKhau> findByDotThuPhiIdAndTrangThaiNot(Long dotThuPhiId, TrangThaiThuPhi trangThai);
    Optional<ThuPhiHoKhau> findByHoKhauIdAndDotThuPhiIdAndTrangThaiNot(
            Long hoKhauId, Long dotThuPhiId, TrangThaiThuPhi trangThai);
    boolean existsByIdAndHoKhauIdAndTrangThaiNotAndDotThuPhiLoai(
            Long id, Long hoKhauId, TrangThaiThuPhi trangThai, LoaiThuPhi loai);
    boolean existsByHoKhauIdAndTrangThai(Long hoKhauId, TrangThaiThuPhi trangThai);
    void deleteByDotThuPhiId(Long dotThuPhiId);

    /** Khoản cư dân được xem: đợt bắt buộc, chưa huỷ, chưa nộp lên trước rồi tới đợt mới nhất. */
    @Query("""
            SELECT t FROM ThuPhiHoKhau t JOIN FETCH t.dotThuPhi d
            WHERE t.hoKhau.id = :hoKhauId AND t.trangThai <> 'DA_HUY' AND d.loai = 'BAT_BUOC'
            ORDER BY CASE WHEN t.trangThai = 'CHUA_NOP' THEN 0 ELSE 1 END, d.ngayBatDau DESC, t.id DESC
            """)
    List<ThuPhiHoKhau> khoanBatBuocCuaHo(Long hoKhauId);

    /** Khoản đã chốt mà chưa nộp của các hộ chưa xoá, dùng cho báo cáo công nợ. */
    @Query("""
            SELECT t FROM ThuPhiHoKhau t JOIN FETCH t.hoKhau h JOIN FETCH t.dotThuPhi d
            WHERE t.trangThai = 'CHUA_NOP' AND t.tongPhi > 0 AND h.ngayXoa IS NULL
            ORDER BY h.soHoKhau, d.ngayBatDau, t.id
            """)
    List<ThuPhiHoKhau> khoanConNo();

    /** Khoá dòng để tiền mặt và IPN không cùng lúc đổi trạng thái một khoản. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM ThuPhiHoKhau t WHERE t.id = :id")
    Optional<ThuPhiHoKhau> khoaTheoId(Long id);
}
