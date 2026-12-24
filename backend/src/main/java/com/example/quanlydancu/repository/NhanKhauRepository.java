package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.NhanKhau;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface NhanKhauRepository extends JpaRepository<NhanKhau, Long> {
    // --- Search theo tên, thêm CCCD nếu timCccd (contains, không phân biệt hoa-thường)
    @Query("SELECT n FROM NhanKhau n WHERE n.ngayXoa IS NULL AND (LOWER(n.hoTen) LIKE LOWER(CONCAT('%', :keyword, '%')) OR (:timCccd = TRUE AND n.cmndCccd LIKE CONCAT('%', :keyword, '%')))")
    List<NhanKhau> timTheoTenHoacCccd(@Param("keyword") String keyword, @Param("timCccd") boolean timCccd);

    // --- Chỉ người chưa bị xoá mềm. findById/findAll vẫn trả cả người đã xoá.
    List<NhanKhau> findByNgayXoaIsNullOrderByIdAsc();
    List<NhanKhau> findByHoKhauIdAndNgayXoaIsNullOrderByIdAsc(Long hoKhauId);
    Optional<NhanKhau> findByIdAndNgayXoaIsNull(Long id);

    // --- Kiểm tra CCCD có tồn tại không (trả về boolean để tránh lỗi unique result)
    boolean existsByCmndCccdAndNgayXoaIsNull(String cmndCccd);
    boolean existsByCmndCccdAndIdNotAndNgayXoaIsNull(String cmndCccd, Long id);

    // --- Số người phải tính phí vào một ngày: trừ người đã khai tử và người đang tạm vắng

    @Query("""
            SELECT COUNT(n)
            FROM NhanKhau n
            WHERE n.hoKhauId = :hoKhauId
              AND n.ngayXoa IS NULL
              AND (n.trangThai IS NULL OR n.trangThai <> 'KHAI_TU')
              AND (n.tamVangDen IS NULL OR n.tamVangDen < :ngay OR n.tamVangTu > :ngay)
            """)
    long countActiveMembers(@Param("hoKhauId") Long hoKhauId, @Param("ngay") LocalDate ngay);

    interface SoNguoiTheoHo {
        Long getHoKhauId();
        Long getSoNguoi();
    }

    // Cùng điều kiện với countActiveMembers, cho mọi hộ trong một truy vấn
    @Query("""
            SELECT n.hoKhauId AS hoKhauId, COUNT(n) AS soNguoi
            FROM NhanKhau n
            WHERE n.ngayXoa IS NULL
              AND (n.trangThai IS NULL OR n.trangThai <> 'KHAI_TU')
              AND (n.tamVangDen IS NULL OR n.tamVangDen < :ngay OR n.tamVangTu > :ngay)
            GROUP BY n.hoKhauId
            """)
    List<SoNguoiTheoHo> countActiveMembersByHoKhau(@Param("ngay") LocalDate ngay);

    // --- Projection cho thống kê giới tính
    interface GenderCount {
        String getGioiTinh();
        Long getTotal();
    }

    @Query("""
           SELECT n.gioiTinh AS gioiTinh, COUNT(n) AS total
           FROM NhanKhau n
           WHERE n.ngayXoa IS NULL
           GROUP BY n.gioiTinh
           """)
    List<GenderCount> countByGioiTinh();
}
