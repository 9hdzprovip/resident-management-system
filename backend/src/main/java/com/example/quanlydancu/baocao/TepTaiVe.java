package com.example.quanlydancu.baocao;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Trả file cho trình duyệt tải về. Tên file chỉ dùng chữ không dấu để frontend đọc thẳng từ header. */
public final class TepTaiVe {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private TepTaiVe() {}

    public static ResponseEntity<byte[]> xlsx(String ten, byte[] noiDung) {
        return tra(ten + ".xlsx", XLSX, noiDung);
    }

    public static ResponseEntity<byte[]> pdf(String ten, byte[] noiDung) {
        return tra(ten + ".pdf", MediaType.APPLICATION_PDF, noiDung);
    }

    private static ResponseEntity<byte[]> tra(String ten, MediaType loai, byte[] noiDung) {
        return ResponseEntity.ok()
                .contentType(loai)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(ten).build().toString())
                .body(noiDung);
    }
}
