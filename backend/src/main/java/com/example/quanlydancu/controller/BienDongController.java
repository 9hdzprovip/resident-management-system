package com.example.quanlydancu.controller;

import com.example.quanlydancu.dto.response.BienDongResponseDto;
import com.example.quanlydancu.dto.response.TrangDto;
import com.example.quanlydancu.service.BienDongService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bien-dong")
@RequiredArgsConstructor
@Tag(name = "Biến Động", description = "API chỉ đọc để xem nhật ký biến động")
public class BienDongController {

    private final BienDongService bienDongService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Nhật ký biến động theo trang, mới nhất trước")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lấy danh sách thành công")
    })
    public ResponseEntity<TrangDto<BienDongResponseDto>> getTrang(
            @RequestParam(defaultValue = "1") int trang,
            @RequestParam(defaultValue = "20") int kichThuoc) {
        return ResponseEntity.ok(bienDongService.getTrang(trang, kichThuoc));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Lấy chi tiết biến động theo ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tìm thấy biến động"),
            @ApiResponse(responseCode = "404", description = "Không tìm thấy biến động")
    })
    public ResponseEntity<BienDongResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(bienDongService.getByIdDto(id));
    }

}
