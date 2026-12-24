package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.NhanKhau;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface NhanKhauRepository extends JpaRepository<NhanKhau, Long> {
    // --- Search theo tên hoặc CCCD (contains, không phân biệt hoa-thường)
    @Query("SELECT n FROM NhanKhau n WHERE LOWER(n.hoTen) LIKE LOWER(CONCAT('%', :keyword, '%')) OR n.cmndCccd LIKE CONCAT('%', :keyword, '%')")
    List<NhanKhau> findByHoTenContainingIgnoreCase(@Param("keyword") String keyword);

    // --- Tìm nhân khẩu theo hộ khẩu
    List<NhanKhau> findByHoKhauId(Long hoKhauId);
    List<NhanKhau> findAllByOrderByIdAsc();
    List<NhanKhau> findByHoKhauIdOrderByIdAsc(Long hoKhauId);

    // --- Kiểm tra CCCD có tồn tại không (trả về boolean để tránh lỗi unique result)
    boolean existsByCmndCccd(String cmndCccd);
    boolean existsByCmndCccdAndIdNot(String cmndCccd, Long id);

    // --- Số người phải tính phí vào một ngày: trừ người đã khai tử và người đang tạm vắng

    @Query("""
            SELECT COUNT(n)
            FROM NhanKhau n
            WHERE n.hoKhauId = :hoKhauId
              AND (n.trangThai IS NULL OR n.trangThai <> 'KHAI_TU')
              AND (n.tamVangDen IS NULL OR n.tamVangDen < :ngay OR n.tamVangTu > :ngay)
            """)
    long countActiveMembers(@Param("hoKhauId") Long hoKhauId, @Param("ngay") LocalDate ngay);

    // --- Projection cho thống kê giới tính
    interface GenderCount {
        String getGioiTinh();
        Long getTotal();
    }

    @Query("""
           SELECT n.gioiTinh AS gioiTinh, COUNT(n) AS total
           FROM NhanKhau n
           GROUP BY n.gioiTinh
           """)
    List<GenderCount> countByGioiTinh();
}
