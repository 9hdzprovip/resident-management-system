package com.example.quanlydancu.controller;

import com.example.quanlydancu.dto.request.DoiMatKhauRequestDto;
import com.example.quanlydancu.dto.request.LoginRequestDto;
import com.example.quanlydancu.dto.response.LoginResponseDto;
import com.example.quanlydancu.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "API đăng nhập")
public class AuthController {
    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Đăng nhập", description = "Xác thực người dùng và trả về JWT token")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Đăng nhập thành công"),
            @ApiResponse(responseCode = "400", description = "Sai tên đăng nhập hoặc mật khẩu")
    })
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto dto) {
        LoginResponseDto response = authService.login(dto);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/doi-mat-khau")
    @Operation(summary = "Đổi mật khẩu của chính mình", description = "Mọi vai trò đã đăng nhập, cần mật khẩu cũ")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Đổi thành công"),
            @ApiResponse(responseCode = "400", description = "Mật khẩu cũ sai hoặc mật khẩu mới không hợp lệ")
    })
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void doiMatKhau(@Valid @RequestBody DoiMatKhauRequestDto dto, Authentication auth) {
        authService.doiMatKhau(dto, auth.getName());
    }
}
