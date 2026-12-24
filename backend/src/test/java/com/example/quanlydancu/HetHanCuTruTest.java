package com.example.quanlydancu;

import com.example.quanlydancu.service.NhanKhauService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HetHanCuTruTest extends IntegrationTest {

    private static final LocalDate NAY = LocalDate.now();

    @Autowired NhanKhauService service;

    private long ho;
    private long nguoi;

    @BeforeEach
    void taoDuLieu() throws Exception {
        ho = taoHo("HK1");
        nguoi = taoNguoi(ho);
    }

    /** API không nhận ngày đã qua, nên đăng ký từ hôm nay rồi lùi ngày trong DB. */
    private void dangKy(String kieu, LocalDate tu, LocalDate den) throws Exception {
        put("/api/nhan-khau/" + nguoi + "/" + kieu, Map.of("ngayBatDau", NAY.toString(),
                "ngayKetThuc", NAY.plusDays(1).toString(), "lyDo", "Đi làm")).andExpect(status().isOk());
        String cot = kieu.equals("tamvang") ? "tam_vang" : "tam_tru";
        jdbc.update("UPDATE nhan_khau SET " + cot + "_tu = ?, " + cot + "_den = ? WHERE id = ?", tu, den, nguoi);
    }

    private String trangThai() {
        return jdbc.queryForObject("SELECT trang_thai FROM nhan_khau WHERE id = ?", String.class, nguoi);
    }

    @Test
    void ngayCuoiVanConHanHomSauMoiHet() throws Exception {
        dangKy("tamvang", NAY.minusDays(10), NAY);
        assertThat(service.xuLyHetHan(NAY)).isZero();
        assertThat(trangThai()).isEqualTo("TAM_VANG");

        assertThat(service.xuLyHetHan(NAY.plusDays(1))).isEqualTo(1);
        assertThat(trangThai()).isEqualTo("THUONG_TRU");
        assertThat(jdbc.queryForObject("SELECT noi_dung FROM bien_dong WHERE loai = 'HUY_TAM_VANG'", String.class))
                .contains("Tạm vắng của Nguyễn Văn 1 tự hết hạn");
        assertThat(service.xuLyHetHan(NAY.plusDays(1))).as("chạy lại không ghi nhật ký lần nữa").isZero();
    }

    @Test
    void tamTruHetHan() throws Exception {
        dangKy("tamtru", NAY.minusDays(10), NAY.minusDays(1));
        service.xuLyHetHan(NAY);
        assertThat(trangThai()).isEqualTo("THUONG_TRU");
    }

    @Test
    void nguoiTamTruDiVangVeThiVanLaTamTru() throws Exception {
        dangKy("tamtru", NAY.minusDays(30), NAY.plusDays(30));
        dangKy("tamvang", NAY.minusDays(10), NAY.minusDays(1));
        service.xuLyHetHan(NAY);
        assertThat(trangThai()).isEqualTo("TAM_TRU");
        service.xuLyHetHan(NAY.plusDays(31));
        assertThat(trangThai()).isEqualTo("THUONG_TRU");
    }

    @Test
    void phiCuaDotDaQuaVanTruNguoiTamVangLucDo() throws Exception {
        taoNguoi(ho);
        long dot = doc(post("/api/dot-thu-phi", Map.of("tenDot", "Đợt cũ", "loai", "BAT_BUOC", "dinhMuc", 6000,
                "ngayBatDau", NAY.minusDays(20).toString(), "ngayKetThuc", NAY.minusDays(5).toString()))).get("id").asLong();
        dangKy("tamvang", NAY.minusDays(10), NAY.minusDays(1));

        service.xuLyHetHan(NAY);
        get("/api/thu-phi-ho-khau/calculate?hoKhauId=" + ho + "&dotThuPhiId=" + dot)
                .andExpect(jsonPath("$.memberCount").value(1));
    }

    @Test
    void khongDungToiNguoiDaXoa() throws Exception {
        dangKy("tamvang", NAY.minusDays(10), NAY.minusDays(1));
        delete("/api/nhan-khau/" + nguoi).andExpect(status().is2xxSuccessful());
        assertThat(service.xuLyHetHan(NAY)).isZero();
    }
}
