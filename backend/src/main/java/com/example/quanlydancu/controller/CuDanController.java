package com.example.quanlydancu.controller;

import com.example.quanlydancu.baocao.TepTaiVe;
import com.example.quanlydancu.dto.request.EmailCuDanRequestDto;
import com.example.quanlydancu.dto.response.CuDanGiaoDichDto;
import com.example.quanlydancu.dto.response.CuDanHoDto;
import com.example.quanlydancu.dto.response.CuDanKhoanThuDto;
import com.example.quanlydancu.payment.ThanhToanOnlineService;
import com.example.quanlydancu.service.CuDanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cu-dan")
@RequiredArgsConstructor
@Tag(name = "Cổng cư dân", description = "Chỉ trả dữ liệu của hộ gắn với tài khoản đang đăng nhập")
public class CuDanController {

    private final CuDanService service;

    @GetMapping("/ho")
    @PreAuthorize("hasAuthority('CU_DAN')")
    @Operation(summary = "Thông tin hộ của tôi")
    public CuDanHoDto ho(Authentication auth) {
        return service.ho(auth);
    }

    @PutMapping("/email")
    @PreAuthorize("hasAuthority('CU_DAN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Đổi email nhận biên lai và nhắc hạn, gửi chuỗi rỗng để thôi nhận")
    public void doiEmail(@Valid @RequestBody EmailCuDanRequestDto dto, Authentication auth) {
        service.doiEmail(dto.email(), auth);
    }

    @GetMapping("/khoan-thu")
    @PreAuthorize("hasAuthority('CU_DAN')")
    @Operation(summary = "Các khoản đã phát hành của hộ, khoản chưa nộp lên trước")
    public List<CuDanKhoanThuDto> khoanThu(Authentication auth) {
        return service.khoanThu(auth);
    }

    @PostMapping("/khoan-thu/{id}/thanh-toan")
    @PreAuthorize("hasAuthority('CU_DAN')")
    @Operation(summary = "Tạo giao dịch và trang thanh toán online",
            description = "Khoản đang có giao dịch chờ kết quả thì trả 422, trừ khi gửi taoMoi=true")
    public ThanhToanOnlineService.KetQuaTao thanhToan(@PathVariable Long id,
                                                     @RequestParam(defaultValue = "false") boolean taoMoi,
                                                     HttpServletRequest req, Authentication auth) {
        return service.thanhToan(id, taoMoi, req.getRemoteAddr(), auth);
    }

    @GetMapping("/khoan-thu/{id}/bien-lai")
    @PreAuthorize("hasAuthority('CU_DAN')")
    @Operation(summary = "Biên lai PDF của khoản đã nộp")
    public ResponseEntity<byte[]> bienLai(@PathVariable Long id, Authentication auth) {
        return TepTaiVe.pdf("bien-lai-" + id, service.bienLai(id, auth));
    }

    @PostMapping("/giao-dich/{maGiaoDich}/kiem-tra")
    @PreAuthorize("hasAuthority('CU_DAN')")
    @Operation(summary = "Xem kết quả giao dịch, hỏi lại cổng thanh toán nếu còn chờ")
    public CuDanGiaoDichDto kiemTra(@PathVariable String maGiaoDich, Authentication auth) {
        return service.kiemTra(maGiaoDich, auth);
    }
}
