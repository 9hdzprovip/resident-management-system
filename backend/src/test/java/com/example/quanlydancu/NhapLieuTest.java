package com.example.quanlydancu;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NhapLieuTest extends IntegrationTest {

    private static final String KIEM_TRA = "/api/nhap-lieu/kiem-tra";
    private static final String NHAP = "/api/nhap-lieu";
    private static final Object[] COT_HO = {"Số hộ khẩu", "Địa chỉ"};
    private static final Object[] COT_NGUOI = {"Số hộ khẩu", "Họ tên", "Quan hệ với chủ hộ", "Ngày sinh", "Giới tính",
            "Dân tộc", "Quốc tịch", "Quê quán", "Nghề nghiệp", "CMND/CCCD", "Ngày cấp", "Nơi cấp", "Ghi chú"};

    private static Object[] nguoiLon(String ho, String ten, String quanHe, Object cccd) {
        return new Object[]{ho, ten, quanHe, "15/05/1990", "Nam", "Kinh", "Việt Nam", "Hà Nội", null, cccd,
                "15/01/2020", "CA Hà Nội", null};
    }

    private static Object[] treEm(String ho, String ten) {
        return new Object[]{ho, ten, "con", LocalDate.now().minusYears(5), "nữ", "Kinh", "Việt Nam", "Hà Nội",
                null, null, null, null, null};
    }

    private static byte[] file(List<Object[]> ho, List<Object[]> nguoi) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle ngay = wb.createCellStyle();
            ngay.setDataFormat(wb.createDataFormat().getFormat("dd/mm/yyyy"));
            ghi(wb.createSheet("Hộ khẩu"), COT_HO, ho, ngay);
            ghi(wb.createSheet("Nhân khẩu"), COT_NGUOI, nguoi, ngay);
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static void ghi(Sheet sheet, Object[] cot, List<Object[]> dong, CellStyle ngay) {
        List<Object[]> tatCa = new ArrayList<>(dong);
        tatCa.add(0, cot);
        for (int i = 0; i < tatCa.size(); i++) {
            Row r = sheet.createRow(i);
            for (int c = 0; c < tatCa.get(i).length; c++) {
                Object v = tatCa.get(i)[c];
                Cell o = r.createCell(c);
                if (v instanceof LocalDate d) {
                    o.setCellValue(d);
                    o.setCellStyle(ngay);
                } else if (v instanceof Number n) {
                    o.setCellValue(n.doubleValue());
                } else if (v != null) {
                    o.setCellValue(v.toString());
                }
            }
        }
    }

    private ResultActions gui(String vaiTro, String url, byte[] file) throws Exception {
        return mvc.perform(multipart(url).file(new MockMultipartFile("file", "ho.xlsx", null, file))
                .header("Authorization", "Bearer " + jwtUtil.generateToken(vaiTro.toLowerCase(), vaiTro, null)));
    }

    private List<String> loi(byte[] file) throws Exception {
        List<String> kq = new ArrayList<>();
        for (JsonNode l : doc(gui("TOTRUONG", KIEM_TRA, file).andExpect(status().isOk())).get("loi")) {
            kq.add(l.get("sheet").asText() + "|" + l.get("dong").asInt() + "|" + l.get("cot").asText("") + "|"
                    + l.get("noiDung").asText());
        }
        return kq;
    }

    private long dem(String bang) {
        return jdbc.queryForObject("SELECT count(*) FROM " + bang, Long.class);
    }

    @Test
    void xemTruocKhongGhiRoiNhapThatThiGhiDu() throws Exception {
        long coSan = taoHo("CU");
        byte[] f = file(List.<Object[]>of(new Object[]{"HK1", "Số 5 ngõ 12"}, new Object[]{102, "Số 7"}),
                List.of(nguoiLon("HK1", "Nguyễn Văn An", "Chủ hộ", "001090000001"), treEm("HK1", "Nguyễn Thị Bé"),
                        nguoiLon("102", "Trần Văn Ba", "chủ hộ", 1090000002L), // ô kiểu số mất hai số 0 đầu
                        nguoiLon("CU", "Lê Thị Tư", "Vợ", "001090000003")));
        long nhatKy = dem("bien_dong");

        gui("TOTRUONG", KIEM_TRA, f).andExpect(status().isOk())
                .andExpect(jsonPath("$.loi").isEmpty())
                .andExpect(jsonPath("$.soHoMoi").value(2)).andExpect(jsonPath("$.soNguoi").value(4))
                .andExpect(jsonPath("$.ho[0].tenChuHo").value("Nguyễn Văn An"))
                .andExpect(jsonPath("$.ho[2].daCo").value(true));
        assertThat(dem("nhan_khau")).isZero();
        assertThat(dem("bien_dong")).isEqualTo(nhatKy);

        gui("TOTRUONG", NHAP, f).andExpect(status().isOk());
        assertThat(jdbc.queryForList("SELECT ten_chu_ho || '|' || dia_chi FROM ho_khau WHERE so_ho_khau <> 'CU' ORDER BY id", String.class))
                .containsExactly("Nguyễn Văn An|Số 5 ngõ 12", "Trần Văn Ba|Số 7");
        assertThat(jdbc.queryForList("SELECT concat_ws('|', ho_ten, quan_he_chu_ho, gioi_tinh, cmnd_cccd, trang_thai) FROM nhan_khau ORDER BY id", String.class))
                .containsExactly("Nguyễn Văn An|Chủ hộ|Nam|001090000001|THUONG_TRU", "Nguyễn Thị Bé|Con|Nữ|THUONG_TRU",
                        "Trần Văn Ba|Chủ hộ|Nam|001090000002|THUONG_TRU", "Lê Thị Tư|Vợ/Chồng|Nam|001090000003|THUONG_TRU");
        assertThat(jdbc.queryForObject("SELECT ho_khau_id FROM nhan_khau WHERE ho_ten = 'Lê Thị Tư'", Long.class)).isEqualTo(coSan);
        assertThat(dem("bien_dong")).as("mỗi hộ và mỗi người một dòng nhật ký").isEqualTo(nhatKy + 6);

        // Bấm nhập lần nữa: mọi thứ đã có nên không ghi trùng
        gui("TOTRUONG", NHAP, f).andExpect(status().isUnprocessableEntity());
        assertThat(dem("nhan_khau")).isEqualTo(4);
    }

    @Test
    void baoDungOVaKhongGhiGiKhiConLoi() throws Exception {
        long ho = taoHo("CU");
        var daCo = nguoiLon(ho);
        daCo.put("cmndCccd", "001090000009");
        post("/api/nhan-khau", daCo).andExpect(status().isCreated());

        Object[] saiNgay = nguoiLon("HK1", "C", "Con", "001090000003");
        saiNgay[3] = "31/02/1990";
        Object[] thieuQue = nguoiLon("HK1", "D", "Con", "001090000004");
        thieuQue[7] = "  ";
        byte[] f = file(List.<Object[]>of(new Object[]{"HK1", "Số 5"}, new Object[]{"HK1", "Số 6"}, new Object[]{"CU", "Số 7"},
                        new Object[]{"HK2", "Số 8"}),
                List.of(nguoiLon("HK1", "A", "Chủ hộ", "001090000001"),
                        nguoiLon("HK1", "B", "Con", "001090000001"),
                        saiNgay, thieuQue,
                        nguoiLon("HK1", "E", "Cháu", "001090000005"),
                        nguoiLon("HK1", "F", "Con", "001090000009"),
                        nguoiLon("HK9", "G", "Con", "001090000006"),
                        nguoiLon("CU", "H", "Chủ hộ", "001090000007"),
                        nguoiLon("HK1", "I", "Con", null)));

        assertThat(loi(f)).containsExactlyInAnyOrder(
                "Hộ khẩu|3|Số hộ khẩu|Trùng với dòng 2",
                "Hộ khẩu|4|Số hộ khẩu|Hộ CU đã có trong hệ thống. Muốn thêm người thì xoá dòng này",
                "Hộ khẩu|5||Hộ HK2 chưa có ai là Chủ hộ trong sheet Nhân khẩu",
                "Nhân khẩu|3|CMND/CCCD|Trùng với dòng 2",
                "Nhân khẩu|4|Ngày sinh|Không phải ngày hợp lệ. Ghi theo ngày/tháng/năm, ví dụ 15/05/1990",
                "Nhân khẩu|5|Quê quán|Quê quán không được để trống",
                "Nhân khẩu|6|Quan hệ với chủ hộ|Chỉ nhận: Chủ hộ, Vợ/Chồng, Con, Bố/Mẹ, Khác",
                "Nhân khẩu|7|CMND/CCCD|Đã thuộc về một người khác trong hệ thống",
                "Nhân khẩu|8|Số hộ khẩu|Hộ HK9 không có trong sheet Hộ khẩu và cũng chưa có trong hệ thống",
                "Nhân khẩu|9|Quan hệ với chủ hộ|Hộ CU đã có trong hệ thống nên không nhập thêm chủ hộ",
                "Nhân khẩu|10|CMND/CCCD|Người từ 14 tuổi trở lên phải có CMND/CCCD");
        gui("ADMIN", NHAP, f).andExpect(status().isUnprocessableEntity());
        assertThat(dem("ho_khau")).isEqualTo(1);
        assertThat(dem("nhan_khau")).isEqualTo(1);
    }

    @Test
    void tuChoiFileHongFileRongVaFileSaiMau() throws Exception {
        gui("ADMIN", KIEM_TRA, "khong phai excel".getBytes()).andExpect(status().isBadRequest());
        gui("ADMIN", KIEM_TRA, file(List.of(), List.of())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("File chưa có dòng dữ liệu nào"));
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            wb.createSheet("Nhân khẩu").createRow(0).createCell(0).setCellValue("Họ tên");
            wb.write(out);
            assertThat(loi(out.toByteArray())).contains("Nhân khẩu|1|CMND/CCCD|Thiếu cột này");
        }
        goi("ADMIN", HttpMethod.POST, KIEM_TRA, Map.of()).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void fileMauDungDuocNgay() throws Exception {
        byte[] mau = get("/api/nhap-lieu/mau").andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(mau)); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Row ho = wb.getSheet("Hộ khẩu").createRow(1);
            ho.createCell(0).setCellValue("HK1");
            ho.createCell(1).setCellValue("Số 5");
            Row nguoi = wb.getSheet("Nhân khẩu").createRow(1);
            Object[] v = nguoiLon("HK1", "A", "Chủ hộ", "001090000001");
            for (int c = 0; c < v.length; c++) {
                assertThat(wb.getSheet("Nhân khẩu").getRow(0).getCell(c).getStringCellValue()).isEqualTo(COT_NGUOI[c]);
                nguoi.createCell(c).setCellValue(v[c] == null ? "" : v[c].toString());
            }
            wb.write(out);
            assertThat(loi(out.toByteArray())).isEmpty();
        }
    }

    @Test
    void nhapLaiDuocFileXuatTuBaoCao() throws Exception {
        long ho = taoHo("HK1");
        var m = nguoiLon(ho);
        m.put("quanHeChuHo", "Chủ hộ");
        long nguoi = doc(post("/api/nhan-khau", m).andExpect(status().isCreated())).get("id").asLong();
        byte[] f = get("/api/bao-cao/ho-khau").andReturn().getResponse().getContentAsByteArray();
        delete("/api/ho-khau/" + ho).andExpect(status().isNoContent());

        gui("TOTRUONG", NHAP, f).andExpect(status().isOk()).andExpect(jsonPath("$.soNguoi").value(1));

        // Người tạm vắng mà nhập thành thường trú thì sẽ bị tính phí sai, nên phải báo lỗi
        jdbc.update("UPDATE nhan_khau SET trang_thai = 'TAM_VANG' WHERE id > ?", nguoi);
        f = get("/api/bao-cao/ho-khau").andReturn().getResponse().getContentAsByteArray();
        assertThat(loi(f)).anyMatch(l -> l.startsWith("Nhân khẩu|2|Tình trạng|"));
    }
}
