package com.example.quanlydancu.payment;

import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.exception.BadRequestException;
import com.example.quanlydancu.repository.GiaoDichThanhToanRepository;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Thanh toán", description = "Thanh toán online và đối soát")
public class ThanhToanController {

    private final VnpayGateway vnpay;
    private final ThanhToanOnlineService service;
    private final GiaoDichThanhToanRepository giaoDichRepo;
    private final JdbcTemplate jdbc;

    public record TaoThanhToanDto(@NotNull Long hoKhauId, @NotNull Long dotThuPhiId) {}

    @PostMapping("/api/thanh-toan/online")
    @PreAuthorize("hasAnyAuthority('ADMIN','KETOAN')")
    @Operation(summary = "Tạo trang thanh toán online cho khoản thu bắt buộc của một hộ")
    public ThanhToanOnlineService.KetQuaTao tao(@Valid @RequestBody TaoThanhToanDto dto,
                                               HttpServletRequest req, Authentication auth) {
        return service.tao(dto.hoKhauId(), dto.dotThuPhiId(), req.getRemoteAddr(), auth.getName());
    }

    @PostMapping("/api/thanh-toan/{maGiaoDich}/kiem-tra")
    @PreAuthorize("hasAnyAuthority('ADMIN','KETOAN')")
    @Operation(summary = "Xem kết quả giao dịch, hỏi lại cổng thanh toán nếu còn chờ")
    public GiaoDichResponseDto kiemTra(@PathVariable String maGiaoDich) {
        return service.kiemTra(maGiaoDich);
    }

    /** VNPAY gọi trực tiếp, không có JWT. Luôn trả HTTP 200 kèm RspCode. */
    @GetMapping("/api/thanh-toan/vnpay/ipn")
    @Operation(summary = "IPN của VNPAY")
    public Map<String, String> ipn(@RequestParam Map<String, String> thamSo) {
        return Map.of("RspCode", xuLyIpn(thamSo), "Message", "Processed");
    }

    String xuLyIpn(Map<String, String> thamSo) {
        if (!vnpay.chuKyHopLe(thamSo)) {
            log.warn("IPN sai chữ ký, vnp_TxnRef={}", thamSo.get("vnp_TxnRef"));
            return "97";
        }
        String ma;
        try {
            ma = service.xuLyKetQua(KenhThanhToan.VNPAY, VnpayGateway.docIpn(thamSo));
        } catch (RuntimeException e) {
            log.error("Xử lý IPN lỗi, vnp_TxnRef={}", thamSo.get("vnp_TxnRef"), e);
            ma = "99";
        }
        jdbc.update("INSERT INTO vnpay_ipn (ma_giao_dich, tham_so, rsp_code) VALUES (?, ?, ?)",
                thamSo.get("vnp_TxnRef"), thamSo.toString(), ma);
        return ma;
    }

    /** SePay gọi trực tiếp, không có JWT. Trả 503 khi chưa hỏi lại được SePay, để được báo lại. */
    @PostMapping("/api/thanh-toan/sepay/ipn")
    @Operation(summary = "IPN của SePay")
    public ResponseEntity<Map<String, Boolean>> ipnSepay(@RequestBody JsonNode body) {
        boolean xong = service.nhanBaoSepay(body.path("order").path("order_invoice_number").asText());
        return ResponseEntity.status(xong ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("success", xong));
    }

    public record DoiSoatDto(BigDecimal tongTienMat, BigDecimal tongOnline, long soGiaoDichCho,
                             List<GiaoDichResponseDto> canXuLy, List<GiaoDichResponseDto> giaoDich) {}

    @GetMapping("/api/doi-soat")
    @PreAuthorize("hasAnyAuthority('ADMIN','KETOAN')")
    @Operation(summary = "Giao dịch theo ngày tạo, kèm các trường hợp kế toán cần xử lý")
    public DoiSoatDto doiSoat(@RequestParam LocalDate tuNgay, @RequestParam LocalDate denNgay) {
        if (denNgay.isBefore(tuNgay)) {
            throw new BadRequestException("Đến ngày phải sau hoặc bằng từ ngày");
        }
        List<GiaoDichResponseDto> ds = giaoDichRepo
                .findTrongKhoang(tuNgay.atStartOfDay(), denNgay.plusDays(1).atStartOfDay())
                .stream().map(GiaoDichResponseDto::tu).toList();
        List<GiaoDichResponseDto> thanhCong = ds.stream()
                .filter(g -> g.trangThai() == TrangThaiGiaoDich.THANH_CONG).toList();
        return new DoiSoatDto(
                tong(thanhCong, true),
                tong(thanhCong, false),
                ds.stream().filter(g -> g.trangThai() == TrangThaiGiaoDich.CHO).count(),
                thanhCong.stream().filter(g -> g.trangThaiKhoan() == TrangThaiThuPhi.NOP_THUA
                        || g.trangThaiKhoan() == TrangThaiThuPhi.DA_HUY).toList(),
                ds);
    }

    private static BigDecimal tong(List<GiaoDichResponseDto> ds, boolean tienMat) {
        return ds.stream().filter(g -> (g.kenh() == KenhThanhToan.TIEN_MAT) == tienMat).map(GiaoDichResponseDto::soTien)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
