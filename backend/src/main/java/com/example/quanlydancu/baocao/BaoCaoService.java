package com.example.quanlydancu.baocao;

import com.example.quanlydancu.baocao.BangTinh.Cot;
import com.example.quanlydancu.dto.response.HoKhauResponseDto;
import com.example.quanlydancu.dto.response.NhanKhauResponseDto;
import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.entity.HoKhau;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.exception.BadRequestException;
import com.example.quanlydancu.repository.GiaoDichThanhToanRepository;
import com.example.quanlydancu.repository.ThuPhiHoKhauRepository;
import com.example.quanlydancu.service.HoKhauService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Các báo cáo Excel. Mỗi hàm trả về nội dung file .xlsx. */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class BaoCaoService {

    private final HoKhauService hoKhauService;
    private final ThuPhiHoKhauRepository thuPhiRepo;
    private final GiaoDichThanhToanRepository giaoDichRepo;

    private record NguoiTrongHo(HoKhauResponseDto ho, NhanKhauResponseDto nguoi) {}

    /** Hộ khẩu và nhân khẩu đang có. CCCD đã được che theo vai trò người gọi từ {@link HoKhauService}. */
    public byte[] danhSachHo(Authentication auth) {
        List<HoKhauResponseDto> ho = hoKhauService.getAll();
        List<NguoiTrongHo> nguoi = ho.stream()
                .flatMap(h -> h.getListNhanKhau().stream().map(n -> new NguoiTrongHo(h, n))).toList();
        log.info("{} xuất danh sách {} hộ, {} nhân khẩu", auth.getName(), ho.size(), nguoi.size());

        try (BangTinh file = new BangTinh()) {
            return file.sheet("Hộ khẩu", List.<Cot<HoKhauResponseDto>>of(
                            new Cot<>("Số hộ khẩu", 14, HoKhauResponseDto::getSoHoKhau),
                            new Cot<>("Chủ hộ", 26, HoKhauResponseDto::getTenChuHo),
                            new Cot<>("Địa chỉ", 44, HoKhauResponseDto::getDiaChi),
                            new Cot<>("Số nhân khẩu", 14, HoKhauResponseDto::getSoThanhVien),
                            new Cot<>("Ngày lập", 12, HoKhauResponseDto::getNgayTao)), ho)
                    .sheet("Nhân khẩu", List.<Cot<NguoiTrongHo>>of(
                            new Cot<>("Số hộ khẩu", 14, d -> d.ho().getSoHoKhau()),
                            new Cot<>("Họ tên", 26, d -> d.nguoi().getHoTen()),
                            new Cot<>("Quan hệ với chủ hộ", 20, d -> d.nguoi().getQuanHeChuHo()),
                            new Cot<>("Ngày sinh", 12, d -> d.nguoi().getNgaySinh()),
                            new Cot<>("Giới tính", 10, d -> d.nguoi().getGioiTinh()),
                            new Cot<>("Dân tộc", 12, d -> d.nguoi().getDanToc()),
                            new Cot<>("Quốc tịch", 12, d -> d.nguoi().getQuocTich()),
                            new Cot<>("Quê quán", 30, d -> d.nguoi().getQueQuan()),
                            new Cot<>("Nghề nghiệp", 20, d -> d.nguoi().getNgheNghiep()),
                            new Cot<>("CMND/CCCD", 16, d -> d.nguoi().getCmndCccd()),
                            new Cot<>("Ngày cấp", 12, d -> d.nguoi().getNgayCap()),
                            new Cot<>("Nơi cấp", 26, d -> d.nguoi().getNoiCap()),
                            new Cot<>("Tình trạng", 14, d -> tinhTrang(d.nguoi().getTrangThaiHienTai())),
                            new Cot<>("Ghi chú", 30, d -> d.nguoi().getGhiChu())), nguoi)
                    .xong();
        }
    }

    private record NoCuaHo(HoKhau ho, List<ThuPhiHoKhau> khoan) {
        BigDecimal tong(Predicate<ThuPhiHoKhau> loc) {
            return tongTien(khoan.stream().filter(loc).toList());
        }
    }

    /** Khoản đã chốt mà chưa nộp của mọi đợt. Dòng tạm tính của đợt chưa phát hành không phải là nợ. */
    public byte[] congNo() {
        LocalDate nay = LocalDate.now();
        List<ThuPhiHoKhau> khoan = thuPhiRepo.khoanConNo();
        List<NoCuaHo> theoHo = khoan.stream()
                .collect(Collectors.groupingBy(t -> t.getHoKhau().getId(), LinkedHashMap::new, Collectors.toList()))
                .values().stream().map(ds -> new NoCuaHo(ds.get(0).getHoKhau(), ds)).toList();
        BigDecimal tong = tongTien(khoan);
        BigDecimal quaHan = tongTien(khoan.stream().filter(t -> soNgayQuaHan(t, nay) != null).toList());

        try (BangTinh file = new BangTinh()) {
            return file.sheet("Theo hộ", List.<Cot<NoCuaHo>>of(
                            new Cot<>("Số hộ khẩu", 14, d -> d.ho().getSoHoKhau()),
                            new Cot<>("Chủ hộ", 26, d -> d.ho().getTenChuHo()),
                            new Cot<>("Địa chỉ", 44, d -> d.ho().getDiaChi()),
                            new Cot<>("Số khoản", 10, d -> d.khoan().size()),
                            new Cot<>("Còn nợ (đồng)", 16, d -> d.tong(t -> true)),
                            new Cot<>("Trong đó quá hạn", 18, d -> d.tong(t -> soNgayQuaHan(t, nay) != null))),
                            theoHo, "Tổng", null, null, khoan.size(), tong, quaHan)
                    .sheet("Chi tiết", List.<Cot<ThuPhiHoKhau>>of(
                            new Cot<>("Số hộ khẩu", 14, t -> t.getHoKhau().getSoHoKhau()),
                            new Cot<>("Chủ hộ", 26, t -> t.getHoKhau().getTenChuHo()),
                            new Cot<>("Đợt thu", 34, t -> t.getDotThuPhi().getTenDot()),
                            new Cot<>("Hạn nộp", 12, t -> t.getDotThuPhi().getNgayKetThuc()),
                            new Cot<>("Số ngày quá hạn", 16, t -> soNgayQuaHan(t, nay)),
                            new Cot<>("Số người", 10, ThuPhiHoKhau::getSoNguoi),
                            new Cot<>("Số tiền (đồng)", 16, ThuPhiHoKhau::getTongPhi)),
                            khoan, "Tổng", null, null, null, null, null, tong)
                    .xong();
        }
    }

    private record ThuTheoDot(String tenDot, BigDecimal tienMat, BigDecimal online) {}

    /** Tiền đã nhận, tính theo ngày nộp. Khác trang Đối soát, vốn lọc theo ngày tạo giao dịch. */
    public byte[] soThu(LocalDate tuNgay, LocalDate denNgay) {
        if (denNgay.isBefore(tuNgay)) {
            throw new BadRequestException("Đến ngày phải sau hoặc bằng từ ngày");
        }
        List<GiaoDichThanhToan> gd = giaoDichRepo.daNhanTien(tuNgay.atStartOfDay(), denNgay.plusDays(1).atStartOfDay());
        Map<Long, List<GiaoDichThanhToan>> theoDot = gd.stream().collect(Collectors.groupingBy(
                g -> g.getThuPhi().getDotThuPhi().getId(), LinkedHashMap::new, Collectors.toList()));
        List<ThuTheoDot> tongHop = new ArrayList<>();
        theoDot.values().forEach(ds -> tongHop.add(new ThuTheoDot(
                ds.get(0).getThuPhi().getDotThuPhi().getTenDot(), tongNhan(ds, true), tongNhan(ds, false))));
        BigDecimal tienMat = tongNhan(gd, true);
        BigDecimal online = tongNhan(gd, false);

        try (BangTinh file = new BangTinh()) {
            return file.sheet("Sổ thu", List.<Cot<GiaoDichThanhToan>>of(
                            new Cot<>("Ngày nộp", 12, g -> g.getNgayThanhToan().toLocalDate()),
                            new Cot<>("Số hộ khẩu", 14, g -> g.getThuPhi().getHoKhau().getSoHoKhau()),
                            new Cot<>("Chủ hộ", 26, g -> g.getThuPhi().getHoKhau().getTenChuHo()),
                            new Cot<>("Đợt thu", 34, g -> g.getThuPhi().getDotThuPhi().getTenDot()),
                            new Cot<>("Kênh", 12, g -> tenKenh(g.getKenh())),
                            new Cot<>("Số tiền (đồng)", 16, GiaoDichThanhToan::getSoTien),
                            new Cot<>("Người thực hiện", 18, GiaoDichThanhToan::getNguoiThucHien),
                            new Cot<>("Mã giao dịch", 42, GiaoDichThanhToan::getMaGiaoDich),
                            new Cot<>("Mã của cổng thanh toán", 26, GiaoDichThanhToan::getMaGiaoDichNgoai),
                            new Cot<>("Lưu ý", 36, BaoCaoService::luuY)),
                            gd, "Tổng", null, null, null, null, tienMat.add(online))
                    .sheet("Theo đợt", List.<Cot<ThuTheoDot>>of(
                            new Cot<>("Đợt thu", 34, ThuTheoDot::tenDot),
                            new Cot<>("Tiền mặt", 16, ThuTheoDot::tienMat),
                            new Cot<>("Online", 16, ThuTheoDot::online),
                            new Cot<>("Tổng (đồng)", 16, d -> d.tienMat().add(d.online()))),
                            tongHop, "Tổng", tienMat, online, tienMat.add(online))
                    .xong();
        }
    }

    static String tenKenh(KenhThanhToan kenh) {
        return switch (kenh) {
            case TIEN_MAT -> "Tiền mặt";
            case VNPAY -> "VNPAY";
            case SEPAY -> "SePay";
        };
    }

    private static String luuY(GiaoDichThanhToan g) {
        return switch (g.getThuPhi().getTrangThai()) {
            case NOP_THUA -> "Hộ nộp nhiều lần, cần hoàn phần thừa";
            case DA_HUY -> "Khoản thu đã hủy, cần hoàn tiền";
            default -> null;
        };
    }

    private static String tinhTrang(String trangThai) {
        return switch (trangThai == null ? "" : trangThai) {
            case "TAM_TRU" -> "Tạm trú";
            case "TAM_VANG" -> "Tạm vắng";
            case "KHAI_TU" -> "Đã mất";
            default -> "Thường trú";
        };
    }

    private static Long soNgayQuaHan(ThuPhiHoKhau t, LocalDate nay) {
        LocalDate han = t.getDotThuPhi().getNgayKetThuc();
        return han == null || !nay.isAfter(han) ? null : ChronoUnit.DAYS.between(han, nay);
    }

    private static BigDecimal tongTien(List<ThuPhiHoKhau> khoan) {
        return khoan.stream().map(ThuPhiHoKhau::getTongPhi).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal tongNhan(List<GiaoDichThanhToan> gd, boolean tienMat) {
        return gd.stream().filter(g -> (g.getKenh() == KenhThanhToan.TIEN_MAT) == tienMat)
                .map(GiaoDichThanhToan::getSoTien).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
