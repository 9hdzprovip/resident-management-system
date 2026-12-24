package com.example.quanlydancu;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BaoCaoTest extends IntegrationTest {

    private byte[] tai(String vaiTro, String url) throws Exception {
        return goi(vaiTro, HttpMethod.GET, url, null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
    }

    /** Nội dung sheet như người dùng thấy trong Excel, ô trống là chuỗi rỗng. */
    private List<List<String>> doc(byte[] xlsx, String ten) throws Exception {
        try (XSSFWorkbook file = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            Sheet sheet = file.getSheet(ten);
            DataFormatter f = new DataFormatter();
            List<List<String>> dong = new ArrayList<>();
            for (Row r : sheet) {
                List<String> o = new ArrayList<>();
                for (int c = 0; c < sheet.getRow(0).getLastCellNum(); c++) {
                    Cell cell = r.getCell(c);
                    o.add(cell == null ? "" : f.formatCellValue(cell));
                }
                dong.add(o);
            }
            return dong;
        }
    }

    private String chuTrongPdf(byte[] pdf) throws Exception {
        try (PdfReader r = new PdfReader(pdf)) {
            return new PdfTextExtractor(r).getTextFromPage(1);
        }
    }

    private String soThuHomNay() {
        return "/api/bao-cao/so-thu?tuNgay=" + LocalDate.now() + "&denNgay=" + LocalDate.now();
    }

    private long khoanCua(long ho) {
        return jdbc.queryForObject("SELECT id FROM thu_phi_ho_khau WHERE ho_khau_id = ? AND trang_thai <> 'DA_HUY'",
                Long.class, ho);
    }

    @Test
    void danhSachHoCheCccdVoiKeToan() throws Exception {
        long ho = taoHo("HK1");
        var m = nguoiLon(ho);
        m.put("cmndCccd", "001090123456");
        m.put("hoTen", "=1+1"); // không được thành công thức
        post("/api/nhan-khau", m).andExpect(status().isCreated());
        delete("/api/ho-khau/" + taoHo("DA_XOA")).andExpect(status().isNoContent());

        byte[] choToTruong = tai("TOTRUONG", "/api/bao-cao/ho-khau");
        assertThat(doc(choToTruong, "Hộ khẩu")).hasSize(2)
                .element(1).asList().startsWith("HK1", "Chủ HK1", "Hà Nội", "1");
        assertThat(doc(choToTruong, "Nhân khẩu")).hasSize(2)
                .element(1).asList().contains("HK1", "=1+1", "001090123456", "Thường trú");
        assertThat(doc(tai("KETOAN", "/api/bao-cao/ho-khau"), "Nhân khẩu").get(1))
                .contains("*********456").doesNotContain("001090123456");
    }

    @Test
    void congNoChiGomKhoanDaChotChuaNop() throws Exception {
        long no = taoHo("HK1"), daNop = taoHo("HK2"), daXoa = taoHo("HK3");
        for (long ho : new long[]{no, daNop, daXoa}) {
            taoNguoi(ho);
        }
        long dot = taoDotBatBuoc();
        assertThat(doc(tai("ADMIN", "/api/bao-cao/cong-no"), "Chi tiết")).as("chưa phát hành thì chưa có nợ").hasSize(2);

        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(status().isOk());
        thu(daNop, dot).andExpect(status().isCreated());
        delete("/api/ho-khau/" + daXoa).andExpect(status().isNoContent());

        byte[] file = tai("TOTRUONG", "/api/bao-cao/cong-no");
        List<List<String>> theoHo = doc(file, "Theo hộ");
        assertThat(theoHo).hasSize(3);
        assertThat(theoHo.get(1)).containsExactly("HK1", "Chủ HK1", "Hà Nội", "1", "6,000", "0");
        assertThat(theoHo.get(2)).containsExactly("Tổng", "", "", "1", "6,000", "0");

        // Đợt kết thúc 10 ngày trước
        jdbc.update("UPDATE dot_thu_phi SET ngay_bat_dau = ?, ngay_ket_thuc = ?",
                LocalDate.now().minusDays(20), LocalDate.now().minusDays(10));
        file = tai("TOTRUONG", "/api/bao-cao/cong-no");
        assertThat(doc(file, "Theo hộ").get(2)).containsExactly("Tổng", "", "", "1", "6,000", "6,000");
        assertThat(doc(file, "Chi tiết").get(1)).contains("Đợt BAT_BUOC", "10", "6,000");
    }

    @Test
    void soThuTinhTheoNgayNopVaBoKhoanDaHuy() throws Exception {
        long ho1 = taoHo("HK1"), ho2 = taoHo("HK2");
        taoNguoi(ho1);
        taoNguoi(ho2);
        long dot = taoDotBatBuoc();
        thu(ho1, dot).andExpect(status().isCreated());
        thu(ho2, dot).andExpect(status().isCreated());
        delete("/api/thu-phi-ho-khau/" + khoanCua(ho2)).andExpect(status().isOk());

        byte[] file = tai("KETOAN", soThuHomNay());
        List<List<String>> so = doc(file, "Sổ thu");
        assertThat(so).hasSize(3);
        assertThat(so.get(1)).contains("HK1", "Tiền mặt", "6,000", "admin");
        assertThat(so.get(2)).startsWith("Tổng", "", "", "", "", "6,000");
        assertThat(doc(file, "Theo đợt").get(1)).containsExactly("Đợt BAT_BUOC", "6,000", "0", "6,000");

        // Nộp từ tháng trước nhưng hôm nay mới ghi nhận thì không thuộc sổ hôm nay
        jdbc.update("UPDATE giao_dich_thanh_toan SET ngay_thanh_toan = ngay_thanh_toan - INTERVAL '40 days'");
        assertThat(doc(tai("KETOAN", soThuHomNay()), "Sổ thu")).hasSize(2);

        goi("KETOAN", HttpMethod.GET, "/api/bao-cao/so-thu?tuNgay=2026-02-01&denNgay=2026-01-01", null)
                .andExpect(status().isBadRequest());
    }

    @Test
    void bienLaiCoDuThongTinVaDauTiengViet() throws Exception {
        long ho = doc(post("/api/ho-khau", Map.of("soHoKhau", "HK1", "tenChuHo", "Nguyễn Thị Ngọc Ánh",
                "diaChi", "Số 5 ngõ 12, phường Bạch Mai"))).get("id").asLong();
        taoNguoi(ho);
        long dot = taoDotBatBuoc();
        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(status().isOk());
        String url = "/api/thu-phi-ho-khau/" + khoanCua(ho) + "/bien-lai";
        get(url).andExpect(status().isUnprocessableEntity());

        thu(ho, dot).andExpect(status().isCreated());
        get(url).andExpect(header().string("Content-Disposition", "attachment; filename=\"bien-lai-" + khoanCua(ho) + ".pdf\""));
        String chu = chuTrongPdf(tai("KETOAN", url));
        assertThat(chu).contains("BIÊN LAI THU PHÍ", "Nguyễn Thị Ngọc Ánh", "phường Bạch Mai", "6.000 đồng",
                "Sáu nghìn đồng", "Tiền mặt", "Người thu tiền").doesNotContain("admin");

        long daHuy = khoanCua(ho);
        delete("/api/thu-phi-ho-khau/" + daHuy).andExpect(status().isOk());
        get("/api/thu-phi-ho-khau/" + daHuy + "/bien-lai").andExpect(status().isNotFound());
    }

    @Test
    void cuDanChiTaiDuocBienLaiCuaHoMinh() throws Exception {
        long toi = taoHo("HK1"), khac = taoHo("HK2");
        taoNguoi(toi);
        taoNguoi(khac);
        long dot = taoDotBatBuoc();
        thu(toi, dot).andExpect(status().isCreated());
        thu(khac, dot).andExpect(status().isCreated());
        String token = tokenCuDan(toi, "HK1");

        byte[] pdf = goiToken(token, HttpMethod.GET, "/api/cu-dan/khoan-thu/" + khoanCua(toi) + "/bien-lai", null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(chuTrongPdf(pdf)).contains("HK1");
        goiToken(token, HttpMethod.GET, "/api/cu-dan/khoan-thu/" + khoanCua(khac) + "/bien-lai", null)
                .andExpect(status().isNotFound());
    }
}
