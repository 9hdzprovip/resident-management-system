package com.example.quanlydancu.repository;

import com.example.quanlydancu.entity.NhanKhau;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface NhanKhauRepository extends JpaRepository<NhanKhau, Long> {
    // --- Search theo tên, thêm CCCD nếu timCccd (contains, không phân biệt hoa-thường)
    @Query("SELECT n FROM NhanKhau n WHERE n.ngayXoa IS NULL AND (LOWER(n.hoTen) LIKE LOWER(CONCAT('%', :keyword, '%')) OR (:timCccd = TRUE AND n.cmndCccd LIKE CONCAT('%', :keyword, '%')))")
    List<NhanKhau> timTheoTenHoacCccd(@Param("keyword") String keyword, @Param("timCccd") boolean timCccd);

    // --- Chỉ người chưa bị xoá mềm. findById/findAll vẫn trả cả người đã xoá.
    List<NhanKhau> findByNgayXoaIsNullOrderByIdAsc();
    List<NhanKhau> findByHoKhauIdAndNgayXoaIsNullOrderByIdAsc(Long hoKhauId);
    Optional<NhanKhau> findByIdAndNgayXoaIsNull(Long id);

    /** Người đang ở trạng thái tạm trú hoặc tạm vắng mà ngày kết thúc đã qua. */
    @Query("""
            SELECT n FROM NhanKhau n
            WHERE n.ngayXoa IS NULL
              AND ((n.trangThai = 'TAM_VANG' AND n.tamVangDen < :nay)
                OR (n.trangThai = 'TAM_TRU' AND n.tamTruDen < :nay))
            ORDER BY n.id
            """)
    List<NhanKhau> hetHanCuTru(@Param("nay") LocalDate nay);

    // --- Kiểm tra CCCD có tồn tại không (trả về boolean để tránh lỗi unique result)
    boolean existsByCmndCccdAndNgayXoaIsNull(String cmndCccd);
    boolean existsByCmndCccdAndIdNotAndNgayXoaIsNull(String cmndCccd, Long id);

    /** Những số trong danh sách đã thuộc về một người khác, hỏi một lần cho cả file nhập. */
    @Query("SELECT n.cmndCccd FROM NhanKhau n WHERE n.ngayXoa IS NULL AND n.cmndCccd IN :so")
    Set<String> cccdDaCo(@Param("so") Collection<String> so);

    // --- Người phải tính phí vào một ngày: trừ người đã khai tử, người đang tạm vắng,
    // --- và người đã nằm trong một khoản còn hiệu lực của đợt đó (ví dụ vừa tách từ hộ đã chốt khoản)
    String PHAI_TINH_PHI = """
             n.ngayXoa IS NULL
              AND (n.trangThai IS NULL OR n.trangThai <> 'KHAI_TU')
              AND (n.tamVangDen IS NULL OR n.tamVangDen < :ngay OR n.tamVangTu > :ngay)
              AND n.id NOT IN (SELECT p FROM ThuPhiHoKhau t JOIN t.nguoiTinhPhi p
                               WHERE t.dotThuPhi.id = :dotId AND t.trangThai <> 'DA_HUY')
            """;

    @Query("SELECT n.id FROM NhanKhau n WHERE n.hoKhauId = :hoKhauId AND" + PHAI_TINH_PHI)
    Set<Long> nguoiPhaiTinhPhi(@Param("hoKhauId") Long hoKhauId, @Param("dotId") Long dotId, @Param("ngay") LocalDate ngay);

    interface NguoiCuaHo {
        Long getId();
        Long getHoKhauId();
    }

    @Query("SELECT n.id AS id, n.hoKhauId AS hoKhauId FROM NhanKhau n WHERE n.hoKhauId IS NOT NULL AND" + PHAI_TINH_PHI)
    List<NguoiCuaHo> nguoiPhaiTinhPhi(@Param("dotId") Long dotId, @Param("ngay") LocalDate ngay);

    interface TinhOHoKhac {
        Long getHoKhauId();
        String getSoHoKhau();
        Long getSoNguoi();
    }

    /** Số người của mỗi hộ đã được tính trong khoản của hộ khác ở đợt này. */
    @Query("""
            SELECT n.hoKhauId AS hoKhauId, h.soHoKhau AS soHoKhau, COUNT(n) AS soNguoi
            FROM ThuPhiHoKhau t JOIN t.hoKhau h JOIN t.nguoiTinhPhi p JOIN NhanKhau n ON n.id = p
            WHERE t.dotThuPhi.id = :dotId AND t.trangThai <> 'DA_HUY' AND n.ngayXoa IS NULL AND n.hoKhauId <> h.id
            GROUP BY n.hoKhauId, h.soHoKhau
            ORDER BY h.soHoKhau
            """)
    List<TinhOHoKhac> daTinhOHoKhac(@Param("dotId") Long dotId);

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
