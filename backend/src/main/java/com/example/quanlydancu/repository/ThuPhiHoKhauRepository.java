package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.ThuPhiHoKhau;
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
    void deleteByDotThuPhiId(Long dotThuPhiId);

    /** Khoá dòng để tiền mặt và IPN không cùng lúc đổi trạng thái một khoản. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM ThuPhiHoKhau t WHERE t.id = :id")
    Optional<ThuPhiHoKhau> khoaTheoId(Long id);
}
