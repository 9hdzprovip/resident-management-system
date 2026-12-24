package com.example.quanlydancu.baocao;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/** File Excel gồm nhiều sheet dạng bảng: dòng đầu là tên cột, đứng yên khi cuộn. */
public final class BangTinh implements AutoCloseable {

    /** @param rong độ rộng cột tính theo số ký tự */
    public record Cot<T>(String ten, int rong, Function<T, Object> giaTri) {}

    private final XSSFWorkbook file = new XSSFWorkbook();
    private final CellStyle chu = kieu("@", false);
    private final CellStyle so = kieu("#,##0", false);
    private final CellStyle ngay = kieu("dd/mm/yyyy", false);
    private final CellStyle chuDam = kieu("@", true);
    private final CellStyle soDam = kieu("#,##0", true);

    /** @param tong giá trị của dòng tổng theo từng cột, bỏ trống nếu không cần */
    public <T> BangTinh sheet(String ten, List<Cot<T>> cot, List<T> dong, Object... tong) {
        Sheet sheet = file.createSheet(ten);
        Row dau = sheet.createRow(0);
        for (int c = 0; c < cot.size(); c++) {
            ghi(dau, c, cot.get(c).ten(), true);
            sheet.setColumnWidth(c, cot.get(c).rong() * 256);
        }
        sheet.createFreezePane(0, 1);
        for (T d : dong) {
            Row r = sheet.createRow(sheet.getLastRowNum() + 1);
            for (int c = 0; c < cot.size(); c++) {
                ghi(r, c, cot.get(c).giaTri().apply(d), false);
            }
        }
        if (tong.length > 0) {
            Row r = sheet.createRow(sheet.getLastRowNum() + 1);
            for (int c = 0; c < tong.length; c++) {
                ghi(r, c, tong[c], true);
            }
        }
        return this;
    }

    /** Ô còn trống của sheet nhận mọi thứ gõ vào như chữ: không mất số 0 đầu, không bị Excel tự đổi ngày. */
    public BangTinh nhanChu(String ten) {
        Sheet sheet = file.getSheet(ten);
        for (int c = 0; c < sheet.getRow(0).getLastCellNum(); c++) {
            sheet.setDefaultColumnStyle(c, chu);
        }
        return this;
    }

    /** Danh sách chọn cho một cột, tính từ dòng thứ hai. */
    public BangTinh luaChon(String ten, int cot, int soDong, String... giaTri) {
        Sheet sheet = file.getSheet(ten);
        DataValidationHelper h = sheet.getDataValidationHelper();
        sheet.addValidationData(h.createValidation(h.createExplicitListConstraint(giaTri),
                new CellRangeAddressList(1, soDong, cot, cot)));
        return this;
    }

    public byte[] xong() {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            file.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void close() {
        try {
            file.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Chữ luôn ghi là chuỗi: giữ số 0 ở đầu CCCD và không để "=..." thành công thức. */
    private void ghi(Row dong, int cot, Object giaTri, boolean dam) {
        if (giaTri == null) {
            return;
        }
        Cell o = dong.createCell(cot);
        if (giaTri instanceof LocalDate d) {
            o.setCellValue(d);
            o.setCellStyle(ngay);
        } else if (giaTri instanceof Number n) {
            o.setCellValue(n.doubleValue());
            o.setCellStyle(dam ? soDam : so);
        } else {
            o.setCellValue(giaTri.toString());
            o.setCellStyle(dam ? chuDam : chu);
        }
    }

    private CellStyle kieu(String dinhDang, boolean dam) {
        CellStyle kieu = file.createCellStyle();
        kieu.setDataFormat(file.createDataFormat().getFormat(dinhDang));
        if (dam) {
            Font font = file.createFont();
            font.setBold(true);
            kieu.setFont(font);
            kieu.setBorderBottom(BorderStyle.THIN);
        }
        return kieu;
    }
}
