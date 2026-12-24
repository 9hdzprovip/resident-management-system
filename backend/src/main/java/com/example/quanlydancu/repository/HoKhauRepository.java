package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.HoKhau;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HoKhauRepository extends JpaRepository<HoKhau, Long> { 
    // Chỉ các hộ chưa bị xoá mềm. findById/findAll vẫn trả cả hộ đã xoá.
    List<HoKhau> findByNgayXoaIsNullOrderByIdAsc();
    Optional<HoKhau> findByIdAndNgayXoaIsNull(Long id);
    boolean existsByIdAndNgayXoaIsNull(Long id);
    boolean existsBySoHoKhauAndNgayXoaIsNull(String soHoKhau);
}
