package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.BienDong;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BienDongRepository extends JpaRepository<BienDong, Long> {
    /** Nạp kèm hộ và nhân khẩu để lấy tên, tránh một truy vấn cho mỗi dòng. */
    @Override
    @EntityGraph(attributePaths = {"hoKhau", "nhanKhau"})
    Page<BienDong> findAll(Pageable trang);
}
