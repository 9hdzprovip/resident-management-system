package com.example.quanlydancu;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CuDanTest extends IntegrationTest {

    private long hoA;
    private long hoB;
    private long dot;
    private String tokenA;

    @BeforeEach
    void chuanBi() throws Exception {
        hoA = taoHo("HKA");
        hoB = taoHo("HKB");
        taoNguoi(hoA);
        taoNguoi(hoB);
        dot = taoDotBatBuoc();
        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(status().is2xxSuccessful());
        tokenA = tokenCuDan(hoA, "HKA");
    }

    private ResultActions xem(String token, String url) throws Exception {
        return goiToken(token, HttpMethod.GET, "/api/cu-dan" + url, null);
    }

    private ResultActions gui(String token, String url) throws Exception {
        return goiToken(token, HttpMethod.POST, "/api/cu-dan" + url, null);
    }

    private long khoan(long ho) {
        return jdbc.queryForObject("SELECT id FROM thu_phi_ho_khau WHERE ho_khau_id = ? AND trang_thai <> 'DA_HUY'",
                Long.class, ho);
    }

    private String trangThai(long ho) {
        return jdbc.queryForObject("SELECT trang_thai FROM thu_phi_ho_khau WHERE id = ?", String.class, khoan(ho));
    }

    private long soGiaoDich() {
        return jdbc.queryForObject("SELECT count(*) FROM giao_dich_thanh_toan", Long.class);
    }

    private JsonNode nop(String token, long khoanId) throws Exception {
        return doc(gui(token, "/khoan-thu/" + khoanId + "/thanh-toan").andExpect(status().isOk()));
    }

    /** Chọn kết quả trên trang VNPAY giả lập. */
    private void chonKetQua(JsonNode giaoDich, String ma) throws Exception {
        String url = giaoDich.get("url").asText()
                .replace("/api/gia-lap-vnpay?", "/api/gia-lap-vnpay/ket-qua?ma=" + ma + "&").replace("+", "%20");
        mvc.perform(MockMvcRequestBuilders.get(URI.create(url))).andExpect(status().isFound());
    }

    @Test
    void chiThayHoVaKhoanCuaMinh() throws Exception {
        xem(tokenA, "/ho").andExpect(status().isOk())
                .andExpect(jsonPath("$.soHoKhau").value("HKA")).andExpect(jsonPath("$.tenChuHo").value("Chủ HKA"));
        xem(tokenA, "/khoan-thu").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(khoan(hoA)))
                .andExpect(jsonPath("$[0].soTien").value(6000.0))
                .andExpect(jsonPath("$[0].trangThai").value("CHUA_NOP"))
                .andExpect(jsonPath("$[0].ghiChu").doesNotExist());
    }

    @Test
    void chiHienKhoanBatBuocDaPhatHanhVaChuaNopLenTruoc() throws Exception {
        long daNop = khoan(hoA);
        thu(hoA, dot).andExpect(status().isCreated());
        long dot2 = taoDotBatBuoc();
        post("/api/dot-thu-phi/" + dot2 + "/phat-hanh", null).andExpect(status().is2xxSuccessful());
        taoDotBatBuoc(); // chưa phát hành
        long tuNguyen = taoDot("TU_NGUYEN", 0);
        post("/api/thu-phi-ho-khau", Map.of("hoKhauId", hoA, "dotThuPhiId", tuNguyen, "tongPhi", 50000,
                "ngayThu", LocalDate.now().toString())).andExpect(status().isCreated());

        JsonNode ds = doc(xem(tokenA, "/khoan-thu"));
        assertThat(ds.findValuesAsText("trangThai")).isEqualTo(List.of("CHUA_NOP", "DA_NOP"));
        assertThat(ds.get(1).get("id").asLong()).isEqualTo(daNop);
    }

    @Test
    void khoanVaGiaoDichCuaHoKhacTra404() throws Exception {
        gui(tokenA, "/khoan-thu/" + khoan(hoB) + "/thanh-toan").andExpect(status().isNotFound());
        gui(tokenA, "/khoan-thu/99999/thanh-toan").andExpect(status().isNotFound());
        assertThat(soGiaoDich()).isZero();

        String ma = nop(tokenCuDan(hoB, "HKB"), khoan(hoB)).get("maGiaoDich").asText();
        gui(tokenA, "/giao-dich/" + ma + "/kiem-tra").andExpect(status().isNotFound());
        gui(tokenA, "/giao-dich/khong-co/kiem-tra").andExpect(status().isNotFound());
    }

    @Test
    void chuaDoiMatKhauTamThiBiTuChoi() throws Exception {
        String token = doc(dangNhap("HKB", capMatKhau(hoB))).get("token").asText();
        xem(token, "/ho").andExpect(status().isForbidden());
        xem(token, "/khoan-thu").andExpect(status().isForbidden());
        gui(token, "/khoan-thu/" + khoan(hoB) + "/thanh-toan").andExpect(status().isForbidden());
        gui(token, "/giao-dich/x/kiem-tra").andExpect(status().isForbidden());
        assertThat(soGiaoDich()).isZero();
    }

    @Test
    void taiKhoanHoacHoDaXoaThiTokenCuBiTuChoi() throws Exception {
        String tokenB = tokenCuDan(hoB, "HKB");
        long idB = jdbc.queryForObject("SELECT id FROM tai_khoan WHERE ten_dang_nhap = 'HKB'", Long.class);
        delete("/api/tai-khoan/" + idB).andExpect(status().isOk());
        xem(tokenB, "/ho").andExpect(status().isUnauthorized());

        delete("/api/ho-khau/" + hoA).andExpect(status().isNoContent());
        xem(tokenA, "/khoan-thu").andExpect(status().isUnauthorized());

        // Hộ khác nhận lại đúng số hộ khẩu đó: token của chủ cũ vẫn không vào được
        String tokenMoi = tokenCuDan(taoHo("HKA"), "HKA");
        xem(tokenA, "/ho").andExpect(status().isUnauthorized());
        xem(tokenMoi, "/ho").andExpect(status().isOk());
    }

    @Test
    void traThanhCongThiGachNoVaKeToanThayGiaoDich() throws Exception {
        JsonNode gd = nop(tokenA, khoan(hoA));
        chonKetQua(gd, "00");

        assertThat(trangThai(hoA)).isEqualTo("DA_NOP");
        assertThat(trangThai(hoB)).isEqualTo("CHUA_NOP");
        gui(tokenA, "/giao-dich/" + gd.get("maGiaoDich").asText() + "/kiem-tra").andExpect(status().isOk())
                .andExpect(jsonPath("$.trangThai").value("THANH_CONG"))
                .andExpect(jsonPath("$.trangThaiKhoan").value("DA_NOP"))
                .andExpect(jsonPath("$.nguoiThucHien").doesNotExist());
        String nay = LocalDate.now().toString();
        goi("KETOAN", HttpMethod.GET, "/api/doi-soat?tuNgay=" + nay + "&denNgay=" + nay, null)
                .andExpect(jsonPath("$.tongOnline").value(6000.0))
                .andExpect(jsonPath("$.giaoDich[0].nguoiThucHien").value("HKA"));
    }

    @Test
    void traThatBaiHoacHuyGiuaChungThiNopLaiDuoc() throws Exception {
        for (String ma : List.of("51", "24")) {
            chonKetQua(nop(tokenA, khoan(hoA)), ma);
            assertThat(trangThai(hoA)).isEqualTo("CHUA_NOP");
        }
        Thread.sleep(2); // mã giao dịch theo mili giây
        chonKetQua(nop(tokenA, khoan(hoA)), "00");
        assertThat(trangThai(hoA)).isEqualTo("DA_NOP");
    }

    @Test
    void dangChoKetQuaThiPhaiXacNhanMoiTaoGiaoDichMoi() throws Exception {
        long id = khoan(hoA);
        xem(tokenA, "/khoan-thu").andExpect(jsonPath("$[0].maGiaoDichCho").isEmpty());
        JsonNode dau = nop(tokenA, id);
        xem(tokenA, "/khoan-thu").andExpect(jsonPath("$[0].maGiaoDichCho").value(dau.get("maGiaoDich").asText()));

        gui(tokenA, "/khoan-thu/" + id + "/thanh-toan").andExpect(status().isUnprocessableEntity());
        assertThat(soGiaoDich()).isEqualTo(1);

        JsonNode sau = doc(gui(tokenA, "/khoan-thu/" + id + "/thanh-toan?taoMoi=true").andExpect(status().isOk()));
        xem(tokenA, "/khoan-thu").andExpect(jsonPath("$[0].maGiaoDichCho").value(sau.get("maGiaoDich").asText()));

        chonKetQua(sau, "51");
        chonKetQua(dau, "24");
        xem(tokenA, "/khoan-thu").andExpect(jsonPath("$[0].maGiaoDichCho").isEmpty());
        nop(tokenA, id);
    }

    @Test
    void haiTabBamCungLucChiTaoMotGiaoDich() throws Exception {
        long id = khoan(hoA);
        var pool = Executors.newFixedThreadPool(6);
        try {
            Callable<Integer> bam = () -> gui(tokenA, "/khoan-thu/" + id + "/thanh-toan")
                    .andReturn().getResponse().getStatus();
            List<Integer> kq = new ArrayList<>();
            for (var f : pool.invokeAll(Collections.nCopies(6, bam))) {
                kq.add(f.get());
            }
            assertThat(kq).containsOnlyOnce(200).containsOnly(200, 422);
        } finally {
            pool.shutdown();
        }
        assertThat(soGiaoDich()).isEqualTo(1);
    }

    @Test
    void khoanDaNopHoacDaHuyThiKhongTaoDuocGiaoDich() throws Exception {
        long id = khoan(hoA);
        thu(hoA, dot).andExpect(status().isCreated());
        long truoc = soGiaoDich();
        gui(tokenA, "/khoan-thu/" + id + "/thanh-toan").andExpect(status().isUnprocessableEntity());

        delete("/api/thu-phi-ho-khau/" + id).andExpect(status().is2xxSuccessful());
        gui(tokenA, "/khoan-thu/" + id + "/thanh-toan").andExpect(status().isNotFound());
        xem(tokenA, "/khoan-thu").andExpect(jsonPath("$.length()").value(0));
        assertThat(soGiaoDich()).isEqualTo(truoc);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM thu_phi_ho_khau WHERE ho_khau_id = ?", Long.class, hoA))
                .as("không tự tạo khoản mới").isEqualTo(1);
    }
}
