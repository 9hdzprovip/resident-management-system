package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.DotThuPhi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DotThuPhiRepository extends JpaRepository<DotThuPhi, Long> {
}
