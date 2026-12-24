package com.example.quanlydancu.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Response DTO phản ánh đúng các trường trong bảng bien_dong")
public class BienDongResponseDto {

    @JsonProperty("id")
    @Schema(description = "ID biến động", example = "1")
    private Long id;

    @JsonProperty("loai")
    @Schema(description = "Loại biến động", example = "TAM_TRU")
    private String loai;

    @JsonProperty("noiDung")
    @Schema(description = "Nội dung biến động", example = "Nhân khẩu đăng ký tạm trú từ 01/01/2024")
    private String noiDung;

    @JsonProperty("thoiGian")
    @Schema(description = "Thời gian biến động")
    private LocalDateTime thoiGian;

    @JsonProperty("nguoiThucHien")
    @Schema(description = "Tên đăng nhập của người thực hiện")
    private String nguoiThucHien;

    @JsonProperty("hoKhauId")
    @Schema(description = "ID hộ khẩu liên quan (có thể null)")
    private Long hoKhauId;

    @JsonProperty("nhanKhauId")
    @Schema(description = "ID nhân khẩu liên quan (có thể null)")
    private Long nhanKhauId;

    @Schema(description = "Số hộ khẩu, có cả khi hộ đã xoá", example = "HK001")
    private String soHoKhau;

    @Schema(description = "Họ tên nhân khẩu, có cả khi đã xoá", example = "Nguyễn Văn A")
    private String tenNhanKhau;
}
