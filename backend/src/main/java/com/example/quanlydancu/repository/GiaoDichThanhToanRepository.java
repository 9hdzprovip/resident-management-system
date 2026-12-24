package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface GiaoDichThanhToanRepository extends JpaRepository<GiaoDichThanhToan, Long> {

    List<GiaoDichThanhToan> findByThuPhiId(Long thuPhiId);

    Optional<GiaoDichThanhToan> findByKenhAndMaGiaoDich(KenhThanhToan kenh, String maGiaoDich);

    boolean existsByKenhAndMaGiaoDichAndThuPhiHoKhauId(KenhThanhToan kenh, String maGiaoDich, Long hoKhauId);

    boolean existsByThuPhiIdAndKenhAndTrangThai(Long thuPhiId, KenhThanhToan kenh, TrangThaiGiaoDich trangThai);

    List<GiaoDichThanhToan> findByThuPhiHoKhauIdAndKenhAndTrangThaiOrderByIdAsc(
            Long hoKhauId, KenhThanhToan kenh, TrangThaiGiaoDich trangThai);

    /** Khoá dòng để IPN gửi trùng cùng lúc chỉ được xử lý một lần. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM GiaoDichThanhToan g WHERE g.kenh = :kenh AND g.maGiaoDich = :ma")
    Optional<GiaoDichThanhToan> khoaTheoMa(KenhThanhToan kenh, String ma);

    boolean existsByThuPhiDotThuPhiId(Long dotThuPhiId);

    List<GiaoDichThanhToan> findByKenhAndTrangThaiAndNgayTaoBefore(
            KenhThanhToan kenh, TrangThaiGiaoDich trangThai, LocalDateTime truoc);

    @Query("""
            SELECT g FROM GiaoDichThanhToan g
            JOIN FETCH g.thuPhi t JOIN FETCH t.hoKhau JOIN FETCH t.dotThuPhi
            WHERE g.ngayTao >= :tu AND g.ngayTao < :den
            ORDER BY g.ngayTao DESC, g.id DESC
            """)
    List<GiaoDichThanhToan> findTrongKhoang(LocalDateTime tu, LocalDateTime den);
}
