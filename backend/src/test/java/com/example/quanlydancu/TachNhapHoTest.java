package com.example.quanlydancu;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TachNhapHoTest extends IntegrationTest {

    private long ho;
    private long cha;
    private long con;
    private long dau;

    @BeforeEach
    void taoHoBaNguoi() throws Exception {
        ho = taoHo("HK1");
        cha = taoNguoi(ho, "Chủ hộ", "1960-01-01");
        con = taoNguoi(ho, "Con", "1990-01-01");
        dau = taoNguoi(ho, "Con dâu", "1992-01-01");
    }

    private long taoNguoi(long hoId, String quanHe, String ngaySinh) throws Exception {
        var m = nguoiLon(hoId);
        m.put("quanHeChuHo", quanHe);
        m.put("ngaySinh", ngaySinh);
        m.put("ngayCap", LocalDate.now().toString());
        if (LocalDate.parse(ngaySinh).plusYears(14).isAfter(LocalDate.now())) {
            m.remove("cmndCccd");
            m.remove("ngayCap");
            m.remove("noiCap");
        }
        return doc(post("/api/nhan-khau", m).andExpect(status().isCreated())).get("id").asLong();
    }

    private static Map<String, Object> nguoi(long id, String quanHe) {
        return Map.of("nhanKhauId", id, "quanHeChuHo", quanHe);
    }

    private ResultActions tach(String soMoi, List<Map<String, Object>> ds) throws Exception {
        return post("/api/ho-khau/" + ho + "/tach", Map.of("soHoKhau", soMoi, "diaChi", "Hà Nội", "thanhVien", ds));
    }

    private ResultActions nhap(long tu, long vao, List<Map<String, Object>> ds) throws Exception {
        return post("/api/ho-khau/" + tu + "/nhap", Map.of("hoDichId", vao, "thanhVien", ds));
    }

    private Map<String, Object> cot(long nhanKhauId) {
        return jdbc.queryForMap("SELECT ho_khau_id, quan_he_chu_ho FROM nhan_khau WHERE id = ?", nhanKhauId);
    }

    private long soHo() {
        return jdbc.queryForObject("SELECT count(*) FROM ho_khau WHERE ngay_xoa IS NULL", Long.class);
    }

    private void khongDoiGi() {
        assertThat(soHo()).isEqualTo(1);
        for (long id : new long[]{cha, con, dau}) {
            assertThat(cot(id)).containsEntry("ho_khau_id", ho);
        }
    }

    @Test
    void tachChuyenNguoiVaGhiNhatKyOCaHaiHo() throws Exception {
        long moi = doc(tach("HK2", List.of(nguoi(con, "Chủ hộ"), nguoi(dau, "Vợ/Chồng")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.soHoKhau").value("HK2"))
                .andExpect(jsonPath("$.tenChuHo").value("Nguyễn Văn 2"))
                .andExpect(jsonPath("$.soThanhVien").value(2))).get("id").asLong();

        assertThat(cot(con)).containsEntry("ho_khau_id", moi).containsEntry("quan_he_chu_ho", "Chủ hộ");
        assertThat(cot(dau)).containsEntry("ho_khau_id", moi).containsEntry("quan_he_chu_ho", "Vợ/Chồng");
        get("/api/ho-khau/" + ho).andExpect(jsonPath("$.soThanhVien").value(1));
        assertThat(jdbc.queryForList("SELECT ho_khau_id FROM bien_dong WHERE loai = 'TACH_HO' ORDER BY id", Long.class))
                .containsExactly(moi, ho, ho);
    }

    @Test
    void tachSaiThiKhongDoiGi() throws Exception {
        tach("HK2", List.of()).andExpect(status().isBadRequest());
        tach("HK2", List.of(nguoi(con, "Con"))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("đúng một chủ hộ")));
        tach("HK2", List.of(nguoi(con, "Chủ hộ"), nguoi(dau, "Chủ hộ"))).andExpect(status().isBadRequest());
        tach("HK2", List.of(nguoi(con, "Chủ hộ"), nguoi(con, "Con"))).andExpect(status().isBadRequest());
        tach("HK2", List.of(nguoi(con, " "))).andExpect(status().isBadRequest());
        tach("HK1", List.of(nguoi(con, "Chủ hộ"))).andExpect(status().isUnprocessableEntity());
        tach("HK2", List.of(nguoi(cha, "Chủ hộ"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("đang là chủ hộ")));
        khongDoiGi();
    }

    @Test
    void khongTachNguoiCuaHoKhacHoacHoDaXoa() throws Exception {
        long hoKhac = taoHo("HK9");
        long nguoiKhac = taoNguoi(hoKhac, "Chủ hộ", "1980-01-01");
        tach("HK2", List.of(nguoi(con, "Chủ hộ"), nguoi(nguoiKhac, "Khác"))).andExpect(status().isBadRequest());
        assertThat(cot(con)).containsEntry("ho_khau_id", ho);

        delete("/api/ho-khau/" + ho).andExpect(status().isNoContent());
        tach("HK2", List.of(nguoi(con, "Chủ hộ"))).andExpect(status().isNotFound());
    }

    @Test
    void chuHoMoiPhaiDu18TuoiVaConSong() throws Exception {
        LocalDate nay = LocalDate.now();
        long chuaDu = taoNguoi(ho, "Cháu", nay.minusYears(18).plusDays(1).toString());
        tach("HK2", List.of(nguoi(chuaDu, "Chủ hộ"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("18 tuổi")));

        put("/api/nhan-khau/" + con + "/khaitu", Map.of("lyDo", "Bệnh")).andExpect(status().isOk());
        tach("HK2", List.of(nguoi(con, "Chủ hộ"))).andExpect(status().isUnprocessableEntity());

        long vuaDu = taoNguoi(ho, "Cháu", nay.minusYears(18).toString());
        tach("HK2", List.of(nguoi(vuaDu, "Chủ hộ"))).andExpect(status().isCreated());
    }

    @Test
    void hoCuPhaiConNguoiSong() throws Exception {
        put("/api/nhan-khau/" + cha + "/khaitu", Map.of("lyDo", "Tuổi già")).andExpect(status().isOk());
        tach("HK2", List.of(nguoi(con, "Chủ hộ"), nguoi(dau, "Vợ/Chồng"))).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("ở lại")));
        tach("HK2", List.of(nguoi(con, "Chủ hộ"))).andExpect(status().isCreated());
    }

    private long phatHanh(int soKhoan) throws Exception {
        long dot = taoDotBatBuoc();
        phatHanhLai(dot, soKhoan);
        return dot;
    }

    private void phatHanhLai(long dot, int soKhoan) throws Exception {
        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(jsonPath("$.soKhoanDaTao").value(soKhoan));
    }

    private int soNguoiTinhPhi(long hoId, long dot) throws Exception {
        return doc(get("/api/thu-phi-ho-khau/calculate?hoKhauId=" + hoId + "&dotThuPhiId=" + dot)).get("memberCount").asInt();
    }

    private long tachConVaDau() throws Exception {
        return doc(tach("HK2", List.of(nguoi(con, "Chủ hộ"), nguoi(dau, "Vợ/Chồng"))).andExpect(status().isCreated()))
                .get("id").asLong();
    }

    @Test
    void nguoiTachRaKhongBiTinhPhiLanHaiTrongDotDaChot() throws Exception {
        long dot = phatHanh(1);
        long moi = tachConVaDau();

        assertThat(soNguoiTinhPhi(ho, dot)).as("khoản cũ giữ nguyên").isEqualTo(3);
        assertThat(soNguoiTinhPhi(moi, dot)).isZero();
        phatHanhLai(dot, 0);
        thu(moi, dot).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("không có ai phải tính phí")));
        get("/api/thu-phi-ho-khau/overview?dotThuPhiId=" + dot)
                .andExpect(jsonPath("$.tongHo").value(1))
                .andExpect(jsonPath("$.tongDuKien").value(18000.0))
                .andExpect(jsonPath("$.households[1].soHoKhau").value("HK2"))
                .andExpect(jsonPath("$.households[1].ghiChu").value("2 người đã tính ở hộ HK1"));

        assertThat(soNguoiTinhPhi(moi, taoDotBatBuoc())).as("đợt chưa chốt thì tính bình thường").isEqualTo(2);
        taoNguoi(moi, "Con", "2020-01-01");
        assertThat(soNguoiTinhPhi(moi, dot)).as("người mới chưa được tính ở đâu").isEqualTo(1);
    }

    @Test
    void xoaKhoanCuThiMoiHoTinhDungNguoiCuaMinh() throws Exception {
        long dot = phatHanh(1);
        long moi = tachConVaDau();
        long khoan = jdbc.queryForObject("SELECT id FROM thu_phi_ho_khau", Long.class);
        delete("/api/thu-phi-ho-khau/" + khoan).andExpect(status().isOk());

        assertThat(soNguoiTinhPhi(ho, dot)).isEqualTo(1);
        assertThat(soNguoiTinhPhi(moi, dot)).isEqualTo(2);
        phatHanhLai(dot, 2);
    }

    @Test
    void nguoiNhapHoKhongBiTinhPhiLanHai() throws Exception {
        long dot = taoDotBatBuoc();
        thu(ho, dot).andExpect(status().isCreated());
        long dich = taoHo("HK2");
        taoNguoi(dich, "Chủ hộ", "1970-01-01");
        nhap(ho, dich, List.of(nguoi(cha, "Khác"), nguoi(con, "Khác"), nguoi(dau, "Khác"))).andExpect(status().isOk());

        assertThat(soNguoiTinhPhi(dich, dot)).isEqualTo(1);
        get("/api/thu-phi-ho-khau/overview?dotThuPhiId=" + dot).andExpect(jsonPath("$.tongDuKien").value(24000.0));
    }

    @Test
    void migrationChiDienKhoanCuKhiSoNguoiConKhop() throws Exception {
        long hoLech = taoHo("HK5");
        taoNguoi(hoLech, "Chủ hộ", "1970-01-01");
        phatHanh(2);
        jdbc.update("DELETE FROM thu_phi_nhan_khau");
        jdbc.update("UPDATE thu_phi_ho_khau SET so_nguoi = 4 WHERE ho_khau_id = ?", hoLech);

        String sql = new ClassPathResource("db/migration/V10__nguoi_da_tinh_phi.sql").getContentAsString(StandardCharsets.UTF_8);
        jdbc.execute(sql.substring(sql.indexOf("INSERT INTO")));

        assertThat(jdbc.queryForList("SELECT nhan_khau_id FROM thu_phi_nhan_khau", Long.class))
                .containsExactlyInAnyOrder(cha, con, dau);
    }

    @Test
    void nhapChuyenCaHoRoiDongHoCu() throws Exception {
        long dich = taoHo("HK2");
        taoNguoi(dich, "Chủ hộ", "1970-01-01");
        put("/api/nhan-khau/" + dau + "/khaitu", Map.of("lyDo", "Bệnh")).andExpect(status().isOk());
        String token = tokenCuDan(ho, "HK1");

        nhap(ho, dich, List.of(nguoi(cha, "Anh/Chị/Em"), nguoi(con, "Khác"), nguoi(dau, "Khác")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.soHoKhau").value("HK2"))
                .andExpect(jsonPath("$.tenChuHo").value("Chủ HK2"))
                .andExpect(jsonPath("$.soThanhVien").value(4));

        assertThat(cot(cha)).containsEntry("ho_khau_id", dich).containsEntry("quan_he_chu_ho", "Anh/Chị/Em");
        get("/api/ho-khau/" + ho).andExpect(status().isNotFound());
        goiToken(token, HttpMethod.GET, "/api/cu-dan/ho", null).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForList("SELECT ho_khau_id FROM bien_dong WHERE loai = 'NHAP_HO' ORDER BY id", Long.class))
                .containsExactly(dich, dich, dich, ho);
    }

    @Test
    void nhapSaiThiKhongDoiGi() throws Exception {
        nhap(ho, ho, List.of(nguoi(cha, "Khác"))).andExpect(status().isBadRequest());
        nhap(ho, 999, List.of(nguoi(cha, "Khác"))).andExpect(status().isNotFound());
        khongDoiGi();

        long dich = taoHo("HK2");
        nhap(ho, dich, List.of(nguoi(cha, "Khác"), nguoi(con, "Khác"))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("mọi người")));
        nhap(ho, dich, List.of(nguoi(cha, "Chủ hộ"), nguoi(con, "Khác"), nguoi(dau, "Khác")))
                .andExpect(status().isBadRequest());
        assertThat(cot(cha)).containsEntry("ho_khau_id", ho).containsEntry("quan_he_chu_ho", "Chủ hộ");
    }

    @Test
    void hoConNoThiKhongNhapDuoc() throws Exception {
        long dich = taoHo("HK2");
        long dot = taoDotBatBuoc();
        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(status().isOk());
        var tatCa = List.of(nguoi(cha, "Khác"), nguoi(con, "Khác"), nguoi(dau, "Khác"));
        nhap(ho, dich, tatCa).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("chưa nộp")));

        thu(ho, dot).andExpect(status().isCreated());
        nhap(ho, dich, tatCa).andExpect(status().isOk());
    }

    @Test
    void haiLanTachCungLucChiMotLanLayDuocNguoi() throws Exception {
        List<Callable<Integer>> viec = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String so = "HK1" + i;
            viec.add(() -> tach(so, List.of(nguoi(con, "Chủ hộ"))).andReturn().getResponse().getStatus());
        }
        var pool = Executors.newFixedThreadPool(4);
        try {
            List<Integer> ma = new ArrayList<>();
            for (var f : pool.invokeAll(viec)) {
                ma.add(f.get());
            }
            assertThat(ma).containsExactlyInAnyOrder(201, 400, 400, 400);
        } finally {
            pool.shutdown();
        }
        assertThat(soHo()).isEqualTo(2);
    }

    @Test
    void keToanVaCuDanKhongDuocTachNhap() throws Exception {
        for (String vaiTro : new String[]{"KETOAN", "CU_DAN"}) {
            goi(vaiTro, HttpMethod.POST, "/api/ho-khau/" + ho + "/tach", Map.of("soHoKhau", "HK2", "diaChi", "HN",
                    "thanhVien", List.of(nguoi(con, "Chủ hộ")))).andExpect(status().isForbidden());
            goi(vaiTro, HttpMethod.POST, "/api/ho-khau/" + ho + "/nhap", Map.of("hoDichId", 2,
                    "thanhVien", List.of(nguoi(con, "Con")))).andExpect(status().isForbidden());
        }
        khongDoiGi();
    }
}
