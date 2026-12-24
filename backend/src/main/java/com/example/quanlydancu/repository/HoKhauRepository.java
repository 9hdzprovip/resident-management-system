package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.HoKhau;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface HoKhauRepository extends JpaRepository<HoKhau, Long> { 
    // Chỉ các hộ chưa bị xoá mềm. findById/findAll vẫn trả cả hộ đã xoá.
    List<HoKhau> findByNgayXoaIsNullOrderByIdAsc();
    Optional<HoKhau> findByIdAndNgayXoaIsNull(Long id);
    boolean existsByIdAndNgayXoaIsNull(Long id);
    boolean existsBySoHoKhauAndNgayXoaIsNull(String soHoKhau);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HoKhau h WHERE h.id = :id AND h.ngayXoa IS NULL")
    Optional<HoKhau> khoaTheoId(Long id);
}
