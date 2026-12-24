package com.example.quanlydancu.baocao;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequiredArgsConstructor
@Tag(name = "Báo cáo", description = "Xuất Excel và biên lai PDF")
public class BaoCaoController {

    private final BaoCaoService baoCao;
    private final BienLaiService bienLai;

    @GetMapping("/api/bao-cao/ho-khau")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Excel danh sách hộ khẩu và nhân khẩu", description = "Kế toán nhận số CCCD đã che")
    public ResponseEntity<byte[]> danhSachHo(Authentication auth) {
        return TepTaiVe.xlsx("ho-khau-" + LocalDate.now(), baoCao.danhSachHo(auth));
    }

    @GetMapping("/api/bao-cao/cong-no")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Excel công nợ: khoản đã chốt mà chưa nộp của mọi đợt")
    public ResponseEntity<byte[]> congNo() {
        return TepTaiVe.xlsx("cong-no-" + LocalDate.now(), baoCao.congNo());
    }

    @GetMapping("/api/bao-cao/so-thu")
    @PreAuthorize("hasAnyAuthority('ADMIN','KETOAN')")
    @Operation(summary = "Excel sổ thu: tiền đã nhận theo ngày nộp")
    public ResponseEntity<byte[]> soThu(@RequestParam LocalDate tuNgay, @RequestParam LocalDate denNgay) {
        return TepTaiVe.xlsx("so-thu-" + tuNgay + "-den-" + denNgay, baoCao.soThu(tuNgay, denNgay));
    }

    @GetMapping("/api/thu-phi-ho-khau/{id}/bien-lai")
    @PreAuthorize("hasAnyAuthority('ADMIN','KETOAN')")
    @Operation(summary = "Biên lai PDF của khoản đã nộp")
    public ResponseEntity<byte[]> bienLai(@PathVariable Long id) {
        return TepTaiVe.pdf("bien-lai-" + id, bienLai.taoPdf(id));
    }
}
