package com.example.quanlydancu;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BienDongTest extends IntegrationTest {

    /** Cùng một thời điểm để chắc là thứ tự giữa các trang vẫn ổn định. */
    private void taoNhatKy(int so) {
        jdbc.update("INSERT INTO bien_dong(loai, noi_dung, thoi_gian) "
                + "SELECT 'THAY_DOI_THONG_TIN', 'Dòng ' || i, TIMESTAMP '2026-01-01 08:00' FROM generate_series(1, ?) i", so);
    }

    @Test
    void chiaTrangMoiNhatTruoc() throws Exception {
        taoNhatKy(45);
        get("/api/bien-dong").andExpect(status().isOk())
                .andExpect(jsonPath("$.tongSo").value(45))
                .andExpect(jsonPath("$.trang").value(1))
                .andExpect(jsonPath("$.kichThuoc").value(20))
                .andExpect(jsonPath("$.duLieu.length()").value(20))
                .andExpect(jsonPath("$.duLieu[0].noiDung").value("Dòng 45"));
        get("/api/bien-dong?trang=3")
                .andExpect(jsonPath("$.duLieu.length()").value(5))
                .andExpect(jsonPath("$.duLieu[0].noiDung").value("Dòng 5"))
                .andExpect(jsonPath("$.duLieu[4].noiDung").value("Dòng 1"));
        get("/api/bien-dong?trang=9").andExpect(status().isOk()).andExpect(jsonPath("$.duLieu.length()").value(0));
    }

    @Test
    void trangHoacKichThuocSaiTra400() throws Exception {
        for (String q : new String[]{"trang=0", "trang=-1", "trang=abc", "kichThuoc=0", "kichThuoc=101"}) {
            get("/api/bien-dong?" + q).andExpect(status().isBadRequest());
        }
    }

    @Test
    void keTenHoVaNguoiKeCaKhiDaXoa() throws Exception {
        long ho = taoHo("HK1");
        taoNguoi(ho);
        delete("/api/ho-khau/" + ho).andExpect(status().isNoContent());
        get("/api/bien-dong")
                .andExpect(jsonPath("$.duLieu[0].noiDung").value("Xóa hộ khẩu HK1"))
                .andExpect(jsonPath("$.duLieu[0].soHoKhau").value("HK1"))
                .andExpect(jsonPath("$.duLieu[0].tenNhanKhau").doesNotExist())
                .andExpect(jsonPath("$.duLieu[1].tenNhanKhau").value("Nguyễn Văn 1"));
    }
}
