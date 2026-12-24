package com.example.quanlydancu.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Schema(description = "Tài khoản cư dân vừa cấp")
public class TaiKhoanCuDanResponseDto {

    @Schema(description = "Tên đăng nhập, chính là số hộ khẩu", example = "HK001")
    private String tenDangNhap;

    @Schema(description = "Mật khẩu tạm, chỉ trả về một lần")
    private String matKhauTam;
}
