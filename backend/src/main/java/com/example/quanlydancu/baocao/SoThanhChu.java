package com.example.quanlydancu.baocao;

import java.util.StringJoiner;

/** Đọc số tiền bằng chữ trên biên lai: 126000 → "Một trăm hai mươi sáu nghìn đồng". */
final class SoThanhChu {

    private static final long TY = 1_000_000_000L;
    private static final String[] SO = {"không", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín"};

    private SoThanhChu() {}

    static String dong(long soTien) {
        if (soTien < 0) {
            throw new IllegalArgumentException("Số tiền âm");
        }
        StringJoiner chu = new StringJoiner(" ");
        if (soTien == 0) {
            chu.add(SO[0]);
        }
        if (soTien >= TY) {
            duoiTy(chu, soTien / TY, false);
            chu.add("tỷ");
        }
        duoiTy(chu, soTien % TY, soTien >= TY);
        chu.add("đồng");
        String s = chu.toString();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** @param coTruoc phía trước đã có số, nên nhóm này phải đọc đủ cả hàng trăm */
    private static void duoiTy(StringJoiner chu, long n, boolean coTruoc) {
        long[] nhom = {n / 1_000_000, n / 1000 % 1000, n % 1000};
        String[] donVi = {"triệu", "nghìn", null};
        for (int i = 0; i < nhom.length; i++) {
            if (nhom[i] == 0) {
                continue;
            }
            baChuSo(chu, (int) nhom[i], coTruoc);
            if (donVi[i] != null) {
                chu.add(donVi[i]);
            }
            coTruoc = true;
        }
    }

    private static void baChuSo(StringJoiner chu, int n, boolean docHangTram) {
        int tram = n / 100, chuc = n / 10 % 10, le = n % 10;
        boolean coTram = tram > 0 || docHangTram;
        if (coTram) {
            chu.add(SO[tram]).add("trăm");
        }
        if (chuc == 1) {
            chu.add("mười");
        } else if (chuc > 1) {
            chu.add(SO[chuc]).add("mươi");
        } else if (coTram && le > 0) {
            chu.add("linh");
        }
        if (le > 0) {
            chu.add(le == 1 && chuc > 1 ? "mốt" : le == 4 && chuc > 1 ? "tư" : le == 5 && chuc > 0 ? "lăm" : SO[le]);
        }
    }
}
