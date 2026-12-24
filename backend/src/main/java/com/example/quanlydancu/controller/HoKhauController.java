package com.example.quanlydancu.controller;

import com.example.quanlydancu.dto.request.HoKhauRequestDto;
import com.example.quanlydancu.dto.request.HoKhauUpdateDto;
import com.example.quanlydancu.dto.request.NhapHoRequestDto;
import com.example.quanlydancu.dto.request.TachHoRequestDto;
import com.example.quanlydancu.dto.response.HoKhauResponseDto;
import com.example.quanlydancu.dto.response.TaiKhoanCuDanResponseDto;
import com.example.quanlydancu.service.HoKhauService;
import com.example.quanlydancu.service.TachNhapHoService;
import com.example.quanlydancu.service.TaiKhoanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ho-khau")
@RequiredArgsConstructor
@Tag(name = "Hộ Khẩu", description = "API quản lý hộ khẩu")
public class HoKhauController {

    private final HoKhauService hoKhauService;
    private final TaiKhoanService taiKhoanService;
    private final TachNhapHoService tachNhapHoService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Lấy danh sách tất cả hộ khẩu")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lấy danh sách thành công")
    })
    public ResponseEntity<List<HoKhauResponseDto>> getAll() {
        return ResponseEntity.ok(hoKhauService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Lấy hộ khẩu theo ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tìm thấy hộ khẩu"),
            @ApiResponse(responseCode = "404", description = "Không tìm thấy hộ khẩu")
    })
    public ResponseEntity<HoKhauResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(hoKhauService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Tạo hộ khẩu mới")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Tạo thành công"),
            @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ"),
            @ApiResponse(responseCode = "403", description = "Không có quyền")
    })
    public ResponseEntity<HoKhauResponseDto> create(
            @Valid @RequestBody HoKhauRequestDto dto, 
            Authentication auth) {
        HoKhauResponseDto created = hoKhauService.create(dto, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Cập nhật hộ khẩu (partial update)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Cập nhật thành công"),
            @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ"),
            @ApiResponse(responseCode = "403", description = "Không có quyền"),
            @ApiResponse(responseCode = "404", description = "Không tìm thấy hộ khẩu")
    })
    public ResponseEntity<HoKhauResponseDto> update(
            @PathVariable Long id, 
            @RequestBody HoKhauUpdateDto dto, 
            Authentication auth) {
        HoKhauResponseDto updated = hoKhauService.update(id, dto, auth);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Xóa hộ khẩu")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Xóa thành công"),
            @ApiResponse(responseCode = "403", description = "Không có quyền"),
            @ApiResponse(responseCode = "404", description = "Không tìm thấy hộ khẩu")
    })
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) {
        hoKhauService.delete(id, auth);
    }

    @PostMapping("/{id}/tach")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Tách một số thành viên ra lập hộ mới", description = "Trả về hộ mới. Chủ hộ cũ phải ở lại")
    public ResponseEntity<HoKhauResponseDto> tach(@PathVariable Long id, @Valid @RequestBody TachHoRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tachNhapHoService.tach(id, dto));
    }

    @PostMapping("/{id}/nhap")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Nhập cả hộ vào hộ khác", description = "Trả về hộ nhận. Hộ này được đóng lại (xoá mềm)")
    public ResponseEntity<HoKhauResponseDto> nhap(@PathVariable Long id, @Valid @RequestBody NhapHoRequestDto dto) {
        return ResponseEntity.ok(tachNhapHoService.nhap(id, dto));
    }

    @PostMapping("/{id}/tai-khoan")
    @PreAuthorize("hasAuthority('ADMIN')")
    @Operation(summary = "Cấp tài khoản cư dân cho hộ",
            description = "Trả mật khẩu tạm đúng một lần. Hộ đã có tài khoản thì cấp mật khẩu tạm mới")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Cấp thành công"),
            @ApiResponse(responseCode = "403", description = "Không có quyền"),
            @ApiResponse(responseCode = "404", description = "Không tìm thấy hộ khẩu"),
            @ApiResponse(responseCode = "422", description = "Số hộ khẩu trùng tên đăng nhập của tài khoản khác")
    })
    public ResponseEntity<TaiKhoanCuDanResponseDto> capTaiKhoan(@PathVariable Long id) {
        return ResponseEntity.ok(taiKhoanService.capChoHo(id));
    }
}
