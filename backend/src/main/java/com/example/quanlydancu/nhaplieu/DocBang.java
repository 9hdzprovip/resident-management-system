package com.example.quanlydancu.nhaplieu;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Đọc một sheet theo tên cột ở dòng đầu. Thứ tự cột tuỳ ý, cột lạ và dòng trống được bỏ qua. */
final class DocBang {

    private static final DateTimeFormatter NGAY =
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final Map<String, Integer> cot = new HashMap<>();
    private final List<Dong> dong = new ArrayList<>();

    DocBang(Sheet sheet) {
        Row dau = sheet.getRow(0);
        if (dau != null) {
            for (Cell o : dau) {
                String ten = docChu(o);
                if (ten != null) {
                    cot.putIfAbsent(khoa(ten), o.getColumnIndex());
                }
            }
        }
        for (Row r : sheet) {
            if (r.getRowNum() > 0 && cot.values().stream().anyMatch(c -> docChu(r.getCell(c)) != null)) {
                dong.add(new Dong(r));
            }
        }
    }

    boolean coCot(String ten) {
        return cot.containsKey(khoa(ten));
    }

    List<Dong> dong() {
        return dong;
    }

    /** Một dòng dữ liệu. Ô trống trả về null. */
    final class Dong {
        private final Row row;

        private Dong(Row row) {
            this.row = row;
        }

        /** Số dòng như người dùng thấy trong Excel. */
        int so() {
            return row.getRowNum() + 1;
        }

        String chu(String ten) {
            return docChu(o(ten));
        }

        /** Excel bỏ mất số 0 ở đầu khi ô CCCD là kiểu số. Mã tỉnh bắt đầu từ 001 nên chỉ có thể mất 1 hoặc 2 số. */
        String cccd(String ten) {
            String so = chu(ten);
            boolean laSo = o(ten) != null && kieu(o(ten)) == CellType.NUMERIC;
            return laSo && (so.length() == 10 || so.length() == 11) ? "0".repeat(12 - so.length()) + so : so;
        }

        /** @throws IllegalArgumentException nếu ô có nội dung nhưng không phải ngày */
        LocalDate ngay(String ten) {
            Cell o = o(ten);
            if (o != null && kieu(o) == CellType.NUMERIC) {
                if (!DateUtil.isCellDateFormatted(o)) {
                    throw new IllegalArgumentException();
                }
                return o.getLocalDateTimeCellValue().toLocalDate();
            }
            String chu = docChu(o);
            if (chu == null) {
                return null;
            }
            try {
                return chu.contains("-") ? LocalDate.parse(chu) : LocalDate.parse(chu, NGAY);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException(e);
            }
        }

        private Cell o(String ten) {
            Integer c = cot.get(khoa(ten));
            return c == null ? null : row.getCell(c);
        }
    }

    private static String khoa(String ten) {
        return ten.replaceAll("[\\s*]+", " ").strip().toLowerCase(Locale.ROOT);
    }

    private static CellType kieu(Cell o) {
        return o.getCellType() == CellType.FORMULA ? o.getCachedFormulaResultType() : o.getCellType();
    }

    private static String docChu(Cell o) {
        if (o == null) {
            return null;
        }
        String chu = switch (kieu(o)) {
            case STRING -> Normalizer.normalize(o.getStringCellValue(), Normalizer.Form.NFC).strip();
            case NUMERIC -> BigDecimal.valueOf(o.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BOOLEAN -> String.valueOf(o.getBooleanCellValue());
            default -> "";
        };
        return chu.isEmpty() ? null : chu;
    }
}
