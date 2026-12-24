package com.example.quanlydancu.controller;

import com.example.quanlydancu.dto.request.DangKyTamTruTamVangRequestDto;
import com.example.quanlydancu.dto.request.KhaiTuRequestDto;
import com.example.quanlydancu.dto.request.NhanKhauRequestDto;
import com.example.quanlydancu.dto.request.NhanKhauUpdateDto;
import com.example.quanlydancu.dto.response.NhanKhauResponseDto;
import com.example.quanlydancu.entity.NhanKhau;
import com.example.quanlydancu.service.NhanKhauService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import java.util.Map;

@RestController
@RequestMapping("/api/nhan-khau")
@RequiredArgsConstructor
@Tag(name = "Nhân Khẩu", description = "API quản lý nhân khẩu (citizen management)")
public class NhanKhauController {

    private final NhanKhauService nhanKhauService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Lấy danh sách tất cả nhân khẩu", description = "Trả về danh sách đầy đủ thông tin nhân khẩu")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lấy danh sách thành công")
    })
    public ResponseEntity<List<NhanKhauResponseDto>> getAll() {
        return ResponseEntity.ok(nhanKhauService.getAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Lấy thông tin nhân khẩu theo ID", description = "Trả về thông tin chi tiết của một nhân khẩu")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lấy thông tin thành công"),
        @ApiResponse(responseCode = "400", description = "Không tìm thấy nhân khẩu với ID đã cho")
    })
    public ResponseEntity<NhanKhauResponseDto> getById(
            @Parameter(description = "ID của nhân khẩu", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(nhanKhauService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Tạo mới nhân khẩu", description = "Thêm một nhân khẩu mới vào hệ thống")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Tạo nhân khẩu thành công"),
        @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ"),
        @ApiResponse(responseCode = "403", description = "Không có quyền thực hiện thao tác")
    })
    public ResponseEntity<NhanKhauResponseDto> create(
            @Valid @RequestBody NhanKhauRequestDto dto,
            Authentication auth) {
        NhanKhauResponseDto created = nhanKhauService.create(dto, auth);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Cập nhật thông tin nhân khẩu (partial update)", description = "Cập nhật thông tin của nhân khẩu theo ID - chỉ cập nhật các trường được cung cấp")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cập nhật thành công"),
        @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc không tìm thấy nhân khẩu"),
        @ApiResponse(responseCode = "403", description = "Không có quyền thực hiện thao tác")
    })
    public ResponseEntity<NhanKhauResponseDto> update(
            @Parameter(description = "ID của nhân khẩu", example = "1")
            @PathVariable Long id,
            @RequestBody NhanKhauUpdateDto dto,
            Authentication auth) {
        return ResponseEntity.ok(nhanKhauService.update(id, dto, auth));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Xóa nhân khẩu", description = "Xóa nhân khẩu khỏi hệ thống")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Xóa thành công"),
        @ApiResponse(responseCode = "400", description = "Không tìm thấy nhân khẩu"),
        @ApiResponse(responseCode = "403", description = "Không có quyền thực hiện thao tác")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID của nhân khẩu", example = "1")
            @PathVariable Long id,
            Authentication auth) {
        nhanKhauService.delete(id, auth);
        return ResponseEntity.noContent().build();
    }

    // --- TẠM TRÚ ---
    @PutMapping("/{id}/tamtru")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Cập nhật thông tin tạm trú", description = "Cập nhập thông tin tạm trú theo ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cập nhật thành công"),
            @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc không tìm thấy nhân khẩu"),
            @ApiResponse(responseCode = "403", description = "Không có quyền thực hiện thao tác")
    })
    public ResponseEntity<NhanKhauResponseDto> dangKyTamTru(
            @Parameter(description = "ID của nhân khẩu", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody DangKyTamTruTamVangRequestDto dto,
            Authentication auth) {
        return ResponseEntity.ok(nhanKhauService.dangKyTamTru(id, dto, auth));
    }

    @DeleteMapping("/{id}/tamtru")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Huỷ thông tin tạm trú", description = "Huỷ thông tin tạm trú theo ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Xóa thành công"),
            @ApiResponse(responseCode = "400", description = "Không tìm thấy nhân khẩu"),
            @ApiResponse(responseCode = "403", description = "Không có quyền thực hiện thao tác")
    })
    public ResponseEntity<Void> huyTamTru(
            @Parameter(description = "ID của nhân khẩu", example = "1")
            @PathVariable Long id,
            Authentication auth) {
         nhanKhauService.huyTamTru(id, auth);
         return ResponseEntity.noContent().build();
    }

    // --- TẠM VẮNG ---
    @PutMapping("/{id}/tamvang")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Cập nhật thông tin tạm vắng", description = "Cập nhập thông tin tạm vắng theo ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cập nhật thành công"),
            @ApiResponse(responseCode = "400", description = "Dữ liệu không hợp lệ hoặc không tìm thấy nhân khẩu"),
            @ApiResponse(responseCode = "403", description = "Không có quyền thực hiện thao tác")
    })
    public ResponseEntity<NhanKhauResponseDto> dangKyTamVang(
            @Parameter(description = "ID của nhân khẩu", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody DangKyTamTruTamVangRequestDto dto,
            Authentication auth) {

        return ResponseEntity.ok(nhanKhauService.dangKyTamVang(id, dto, auth));
    }

    @DeleteMapping("/{id}/tamvang")
    @Operation(summary = "Huỷ thông tin tạm vắng", description = "Huỷ thông tin tạm vắng theo ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Xóa thành công"),
            @ApiResponse(responseCode = "400", description = "Không tìm thấy nhân khẩu"),
            @ApiResponse(responseCode = "403", description = "Không có quyền thực hiện thao tác")
    })
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    public ResponseEntity<Void> huyTamVang(@PathVariable Long id, Authentication auth) {
        nhanKhauService.huyTamVang(id, auth);
        return ResponseEntity.noContent().build();
    }

    // --- KHAI TỬ ---
    @PutMapping("/{id}/khaitu")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG')")
    @Operation(summary = "Khai tử nhân khẩu", description = "Cập nhật trạng thái khai tử cho nhân khẩu")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Khai tử thành công"),
            @ApiResponse(responseCode = "400", description = "Lý do khai tử không hợp lệ hoặc nhân khẩu không tồn tại")
    })
    public ResponseEntity<NhanKhauResponseDto> khaiTu(
            @Parameter(description = "ID nhân khẩu", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody KhaiTuRequestDto request,
            Authentication auth) {

        return ResponseEntity.ok(
                nhanKhauService.khaiTu(id, request.getLyDo(), auth)
        );
    }

    // Search theo tên
    @GetMapping("/search")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Tìm kiếm nhân khẩu theo tên", description = "Tìm kiếm nhân khẩu có tên chứa từ khóa")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tìm kiếm thành công")
    })
    public ResponseEntity<List<NhanKhauResponseDto>> searchByName(
            @Parameter(description = "Từ khóa tìm kiếm", example = "Nguyen")
            @RequestParam("q") String q) {
        return ResponseEntity.ok(nhanKhauService.searchDtoByName(q));
    }
    // Thống kê giới tính
    @GetMapping("/stats/gender")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(summary = "Thống kê theo giới tính", description = "Thống kê số lượng nhân khẩu theo giới tính")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Thống kê thành công")
    })
    public ResponseEntity<Map<String, Object>> statsGender() {
        return ResponseEntity.ok(nhanKhauService.statsGender());
    }

    // Thống kê theo tuổi (thiếu nhi/đi làm/về hưu)
    @GetMapping("/stats/age")
    @PreAuthorize("hasAnyAuthority('ADMIN','TOTRUONG','KETOAN')")
    @Operation(
            summary = "Thống kê theo độ tuổi",
            description = "Thống kê nhân khẩu theo 3 nhóm: Đi học (≤16 tuổi), Đi làm (17–59 tuổi), Về hưu (≥60 tuổi)"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Thống kê thành công")
    })
    public ResponseEntity<Map<String, Object>> statsByAge() {
        return ResponseEntity.ok(nhanKhauService.statsByAge());
    }


}
