package com.example.quanlydancu.nhaplieu;

import com.example.quanlydancu.baocao.TepTaiVe;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/nhap-lieu")
@RequiredArgsConstructor
@Tag(name = "Nhập liệu", description = "Nhập hộ khẩu và nhân khẩu từ Excel")
public class NhapLieuController {

    private final NhapLieuService service;

    @GetMapping("/mau")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "File Excel mẫu, kèm hướng dẫn cách ghi")
    public ResponseEntity<byte[]> mau() {
        return TepTaiVe.xlsx("mau-nhap-ho-khau", service.fileMau());
    }

    @PostMapping(value = "/kiem-tra", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Đọc thử file và liệt kê lỗi, không ghi gì")
    public KetQuaKiemTra kiemTra(@RequestPart MultipartFile file) throws IOException {
        return service.kiemTra(file.getBytes());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Nhập cả file trong một lần, còn lỗi thì trả 422 và không ghi gì")
    public KetQuaKiemTra nhap(@RequestPart MultipartFile file, Authentication auth) throws IOException {
        return service.nhap(file.getBytes(), auth);
    }
}
