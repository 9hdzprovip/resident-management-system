package com.example.quanlydancu.service;

import com.example.quanlydancu.dto.request.ThuPhiHoKhauRequestDto;
import com.example.quanlydancu.dto.response.ThuPhiHoKhauResponseDto;
import com.example.quanlydancu.entity.DotThuPhi;
import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.entity.HoKhau;
import com.example.quanlydancu.entity.TaiKhoan;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.LoaiThuPhi;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.exception.BadRequestException;
import com.example.quanlydancu.exception.BusinessException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.payment.GhiNhanThanhToanService;
import com.example.quanlydancu.repository.DotThuPhiRepository;
import com.example.quanlydancu.repository.GiaoDichThanhToanRepository;
import com.example.quanlydancu.repository.HoKhauRepository;
import com.example.quanlydancu.repository.NhanKhauRepository;
import com.example.quanlydancu.repository.TaiKhoanRepository;
import com.example.quanlydancu.repository.ThuPhiHoKhauRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Khoản phải thu của từng hộ trong từng đợt.
 *
 * <ul>
 *   <li>BAT_BUOC: soNguoi × dinhMuc × soThang (tính cả tháng đầu và tháng cuối), làm tròn về đồng.</li>
 *   <li>Số tiền được chốt khi phát hành đợt hoặc khi thu, nhân khẩu đổi sau đó không làm đổi khoản đã chốt.
 *       Muốn tính lại thì huỷ khoản rồi phát hành lại.</li>
 *   <li>TU_NGUYEN: số tiền do người nộp quyết định, chỉ có khoản khi đã nộp.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ThuPhiHoKhauService {

    private final ThuPhiHoKhauRepository repo;
    private final HoKhauRepository hoKhauRepo;
    private final DotThuPhiRepository dotThuPhiRepo;
    private final TaiKhoanRepository taiKhoanRepo;
    private final NhanKhauRepository nhanKhauRepo;
    private final GiaoDichThanhToanRepository giaoDichRepo;
    private final GhiNhanThanhToanService ghiNhanThanhToan;

    // ========================================
    // PUBLIC API METHODS
    // ========================================

    /**
     * Lấy tất cả bản ghi thu phí, sắp xếp ổn định theo soHoKhau
     */
    public List<ThuPhiHoKhauResponseDto> getAll() {
        return repo.findByTrangThaiNot(TrangThaiThuPhi.DA_HUY).stream()
                .sorted((t1, t2) -> {
                    String so1 = t1.getHoKhau().getSoHoKhau();
                    String so2 = t2.getHoKhau().getSoHoKhau();
                    if (so1 == null) return 1;
                    if (so2 == null) return -1;
                    return so1.compareTo(so2);
                })
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    /**
     * Lấy tất cả bản ghi thu phí của một hộ khẩu
     */
    public List<ThuPhiHoKhauResponseDto> findByHoKhauId(Long hoKhauId) {
        return repo.findByHoKhauIdAndTrangThaiNot(hoKhauId, TrangThaiThuPhi.DA_HUY).stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    /**
     * Lấy tất cả bản ghi thu phí của một đợt thu phí
     */
    public List<ThuPhiHoKhauResponseDto> findByDotThuPhiId(Long dotThuPhiId) {
        return repo.findByDotThuPhiIdAndTrangThaiNot(dotThuPhiId, TrangThaiThuPhi.DA_HUY).stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    /**
     * Tổng quan thu phí theo đợt – trả về cấu trúc thống kê cuối cùng.
     */
    public Map<String, Object> getOverviewByPeriod(Long dotThuPhiId) {
        DotThuPhi dotThuPhi = dotThuPhiRepo.findById(dotThuPhiId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu phí với ID = " + dotThuPhiId));

        if (dotThuPhi.getLoai() == LoaiThuPhi.BAT_BUOC) {
            return buildMandatoryOverview(dotThuPhi);
        }

        return buildVoluntaryOverview(dotThuPhi);
    }

    private Map<String, Object> buildMandatoryOverview(DotThuPhi dotThuPhi) {
        long soThang = calculateMonths(dotThuPhi.getNgayBatDau(), dotThuPhi.getNgayKetThuc());
        LocalDate refDate = ngayTinhSoNguoi(dotThuPhi);

        Map<Long, ThuPhiHoKhau> recordsByHousehold = repo.findByDotThuPhiIdAndTrangThaiNot(dotThuPhi.getId(), TrangThaiThuPhi.DA_HUY).stream()
                .collect(Collectors.toMap(
                        record -> record.getHoKhau().getId(),
                        record -> record,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));

        List<HoKhau> households = new ArrayList<>(hoKhauRepo.findByNgayXoaIsNullOrderByIdAsc());
        // Hộ đã xoá nhưng từng nộp vẫn phải có mặt, nếu không tổng tiền sẽ thiếu
        recordsByHousehold.values().stream().filter(t -> t.getTrangThai().daThu()).map(ThuPhiHoKhau::getHoKhau)
                .filter(hk -> hk.getNgayXoa() != null).forEach(households::add);
        households.sort(Comparator.comparing(
            HoKhau::getSoHoKhau,
            Comparator.nullsLast(String::compareTo)));
        List<ThuPhiHoKhauResponseDto> rows = new ArrayList<>();

        Map<Long, Set<Long>> nguoiTheoHo = nguoiTheoHo(dotThuPhi, refDate);
        Map<Long, String> tinhOHoKhac = nhanKhauRepo.daTinhOHoKhac(dotThuPhi.getId()).stream()
                .collect(Collectors.toMap(NhanKhauRepository.TinhOHoKhac::getHoKhauId,
                        r -> r.getSoNguoi() + " người đã tính ở hộ " + r.getSoHoKhau(), (a, b) -> a + ", " + b));

        int khongPhaiNop = 0;
        int paidHouseholds = 0;
        BigDecimal tongDuKien = BigDecimal.ZERO;
        BigDecimal tongDaThu = BigDecimal.ZERO;

        for (HoKhau hoKhau : households) {
            ThuPhiHoKhau existing = recordsByHousehold.get(hoKhau.getId());

            if (existing != null) {
                ThuPhiHoKhauResponseDto dto = toResponseDto(existing);
                BigDecimal paidAmount = existing.getTongPhi() == null ? BigDecimal.ZERO : existing.getTongPhi();

                tongDuKien = tongDuKien.add(paidAmount);
                if (existing.getTrangThai().daThu()) {
                    paidHouseholds++;
                    tongDaThu = tongDaThu.add(paidAmount);
                }

                rows.add(dto);
                continue;
            }

            int soNguoi = nguoiTheoHo.getOrDefault(hoKhau.getId(), Set.of()).size();
            if (soNguoi == 0) {
                khongPhaiNop++;
            }
            BigDecimal expected = calculateMandatoryAmount(soNguoi, dotThuPhi.getDinhMuc(), soThang);
            tongDuKien = tongDuKien.add(expected);

            ThuPhiHoKhauResponseDto dto = ThuPhiHoKhauResponseDto.builder()
                    .id(null)
                    .hoKhauId(hoKhau.getId())
                    .soHoKhau(hoKhau.getSoHoKhau())
                    .tenChuHo(hoKhau.getTenChuHo())
                    .dotThuPhiId(dotThuPhi.getId())
                    .tenDot(dotThuPhi.getTenDot())
                    .loaiThuPhi(dotThuPhi.getLoai())
                    .soNguoi(soNguoi)
                    .soThang(soThang)
                    .tongPhi(expected)
                    .trangThai(TrangThaiThuPhi.CHUA_NOP)
                    .ngayThu(null)
                    .ghiChu(tinhOHoKhac.get(hoKhau.getId()))
                    .build();

            rows.add(dto);
        }

        // Hộ không có ai phải tính phí vẫn nằm trong danh sách nhưng không bị coi là chưa nộp
        int totalHouseholds = households.size() - khongPhaiNop;
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("dotThuPhiId", dotThuPhi.getId());
        summary.put("tenDot", dotThuPhi.getTenDot());
        summary.put("loai", dotThuPhi.getLoai());
        summary.put("tongHo", totalHouseholds);
        summary.put("soHoDaNop", paidHouseholds);
        summary.put("soHoChuaNop", Math.max(totalHouseholds - paidHouseholds, 0));
        summary.put("tongDuKien", tongDuKien);
        summary.put("soThang", soThang);
        summary.put("tongDaThu", tongDaThu);
        summary.put("tiLeHoDaNop", calculatePercentage(paidHouseholds, totalHouseholds));
        summary.put("tiLeTienDaThu", calculateRatio(tongDaThu, tongDuKien));
        summary.put("households", rows);

        return summary;
    }

    private Map<String, Object> buildVoluntaryOverview(DotThuPhi dotThuPhi) {
        List<ThuPhiHoKhauResponseDto> households = repo.findByDotThuPhiIdAndTrangThaiNot(dotThuPhi.getId(), TrangThaiThuPhi.DA_HUY).stream()
            .sorted(Comparator.comparing(
                (ThuPhiHoKhau record) -> {
                    HoKhau hoKhau = record.getHoKhau();
                    return hoKhau == null ? null : hoKhau.getSoHoKhau();
                },
                Comparator.nullsLast(String::compareTo)))
                .map(this::toResponseDto)
                .collect(Collectors.toList());

        BigDecimal total = households.stream()
                .map(dto -> dto.getTongPhi() == null ? BigDecimal.ZERO : dto.getTongPhi())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("dotThuPhiId", dotThuPhi.getId());
        summary.put("tenDot", dotThuPhi.getTenDot());
        summary.put("loai", dotThuPhi.getLoai());
        summary.put("tongTienTuNguyen", total);
        summary.put("households", households);
        return summary;
    }

    /**
     * Tính toán phí cho hộ khẩu theo đợt thu phí
     * 
     * @return Map chứa thông tin chi tiết về tính phí
     */
    public Map<String, Object> calculateFee(Long hoKhauId, Long dotThuPhiId) {
        HoKhau hoKhau = hoKhauRepo.findByIdAndNgayXoaIsNull(hoKhauId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ khẩu với ID = " + hoKhauId));

        DotThuPhi dotThuPhi = dotThuPhiRepo.findById(dotThuPhiId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu phí với ID = " + dotThuPhiId));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hoKhauId", hoKhauId);
        result.put("soHoKhau", hoKhau.getSoHoKhau());
        result.put("tenChuHo", hoKhau.getTenChuHo());
        result.put("dotThuPhiId", dotThuPhiId);
        result.put("tenDot", dotThuPhi.getTenDot());
        result.put("loaiThuPhi", dotThuPhi.getLoai());

        if (dotThuPhi.getLoai() == LoaiThuPhi.TU_NGUYEN) {
            result.put("message", "Đợt thu tự nguyện không có định mức cố định. Người dân tự quyết định số tiền đóng góp.");
            result.put("suggestedAmount", dotThuPhi.getDinhMuc());
            return result;
        }

        LocalDate refDate = ngayTinhSoNguoi(dotThuPhi);

        BigDecimal dinhMuc = dotThuPhi.getDinhMuc();
        long soThang = calculateMonths(dotThuPhi.getNgayBatDau(), dotThuPhi.getNgayKetThuc());
        ThuPhiHoKhau daChot = timKhoan(hoKhauId, dotThuPhiId).orElse(null);
        int memberCount = daChot != null ? daChot.getSoNguoi() : nhanKhauRepo.nguoiPhaiTinhPhi(hoKhauId, dotThuPhiId, refDate).size();
        BigDecimal totalFee = daChot != null ? daChot.getTongPhi() : calculateMandatoryAmount(memberCount, dinhMuc, soThang);

        result.put("memberCount", memberCount);
        result.put("soThang", soThang);
        result.put("dinhMuc", dinhMuc);
        result.put("totalFee", totalFee);
        result.put("formula", String.format("%s × %d × %d = %s VND", dinhMuc, memberCount, soThang, totalFee));

        return result;
        }

    /**
     * Tạo bản ghi thu phí mới (ghi nhận thanh toán)
     * 
     * QUY TẮC:
     * - Chỉ cho phép một bản ghi duy nhất cho mỗi hộ khẩu + đợt thu phí
     * - Thanh toán luôn là toàn bộ số tiền (không hỗ trợ thanh toán từng phần)
    * - BAT_BUOC: trạng thái = DA_NOP (do ghi nhận thanh toán đầy đủ)
    * - TU_NGUYEN: ghi nhận số tiền người dân đóng góp
     */
    @Transactional
    public ThuPhiHoKhauResponseDto create(ThuPhiHoKhauRequestDto dto, Authentication auth) {
        
        // Validate household exists
        HoKhau hoKhau = hoKhauRepo.findByIdAndNgayXoaIsNull(dto.getHoKhauId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ khẩu với ID = " + dto.getHoKhauId()));
        
        // Validate fee period exists
        DotThuPhi dotThuPhi = dotThuPhiRepo.findById(dto.getDotThuPhiId())
            .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu phí với ID = " + dto.getDotThuPhiId()));

        if (dotThuPhi.getLoai() == LoaiThuPhi.BAT_BUOC && dto.getTongPhi() != null) {
            throw new BadRequestException("Không được gửi trường 'tongPhi' cho đợt thu bắt buộc!");
        }
        
        ThuPhiHoKhau khoan = timKhoan(dto.getHoKhauId(), dto.getDotThuPhiId()).orElse(null);
        if (khoan != null && khoan.getTrangThai() != TrangThaiThuPhi.CHUA_NOP) {
            throw new BadRequestException(String.format(
                    "Đã tồn tại bản ghi thu phí cho hộ khẩu '%s' trong đợt '%s'. " +
                    "Mỗi hộ khẩu chỉ được có một bản ghi cho mỗi đợt thu phí.",
                    hoKhau.getSoHoKhau(), dotThuPhi.getTenDot()));
        }

        // Validate payment date falls within a period
        validatePaymentDate(dto.getNgayThu(), dotThuPhi);
        
        // Get current user
        TaiKhoan currentUser = getCurrentUser(auth);
        
        if (khoan == null) {
            khoan = dotThuPhi.getLoai() == LoaiThuPhi.TU_NGUYEN
                    ? taoKhoan(hoKhau, dotThuPhi, Set.of(), normalizeVoluntaryAmount(dto.getTongPhi()))
                    : thuKhoanBatBuocMoi(hoKhau, dotThuPhi, dto.getNgayThu());
        }
        khoan.setGhiChu(dto.getGhiChu());
        ghiNhanThanhToan.thuTienMat(khoan, dto.getNgayThu(), currentUser.getTenDangNhap());

        log.info("Thu tiền mặt khoản id={} hoKhau={} dotThuPhi={}", khoan.getId(), hoKhau.getId(), dotThuPhi.getId());
        return toResponseDto(khoan);
    }

    /**
     * Phát hành đợt thu: chốt số tiền cho mọi hộ chưa có khoản. Gọi lại nhiều lần vẫn an toàn.
     *
     * @return số khoản vừa tạo
     */
    @Transactional
    public int phatHanh(Long dotThuPhiId) {
        DotThuPhi dot = dotThuPhiRepo.findById(dotThuPhiId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu phí với ID = " + dotThuPhiId));
        if (dot.getLoai() != LoaiThuPhi.BAT_BUOC) {
            throw new BusinessException("Chỉ phát hành được đợt thu bắt buộc");
        }
        Set<Long> daCoKhoan = repo.findByDotThuPhiIdAndTrangThaiNot(dotThuPhiId, TrangThaiThuPhi.DA_HUY).stream()
                .map(t -> t.getHoKhau().getId()).collect(Collectors.toSet());
        Map<Long, Set<Long>> nguoiTheoHo = nguoiTheoHo(dot, ngayTinhSoNguoi(dot));

        int daTao = 0;
        for (HoKhau ho : hoKhauRepo.findByNgayXoaIsNullOrderByIdAsc()) {
            Set<Long> nguoi = nguoiTheoHo.getOrDefault(ho.getId(), Set.of());
            if (!nguoi.isEmpty() && !daCoKhoan.contains(ho.getId())) {
                taoKhoanBatBuoc(ho, dot, nguoi);
                daTao++;
            }
        }
        return daTao;
    }

    /** Lấy khoản bắt buộc của hộ trong đợt, chưa có thì chốt số tiền và tạo mới. */
    @Transactional
    public ThuPhiHoKhau layHoacTaoKhoanBatBuoc(Long hoKhauId, Long dotThuPhiId) {
        return timKhoan(hoKhauId, dotThuPhiId).orElseGet(() -> {
            HoKhau ho = hoKhauRepo.findByIdAndNgayXoaIsNull(hoKhauId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ khẩu với ID = " + hoKhauId));
            DotThuPhi dot = dotThuPhiRepo.findById(dotThuPhiId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy đợt thu phí với ID = " + dotThuPhiId));
            if (dot.getLoai() != LoaiThuPhi.BAT_BUOC) {
                throw new BusinessException("Thanh toán online chỉ áp dụng cho đợt thu bắt buộc");
            }
            return taoKhoanBatBuoc(ho, dot, nhanKhauRepo.nguoiPhaiTinhPhi(hoKhauId, dotThuPhiId, ngayTinhSoNguoi(dot)));
        });
    }

    /** Huỷ khoản thu ghi nhầm. Bản ghi và giao dịch tiền mặt được giữ lại ở trạng thái DA_HUY. */
    @Transactional
    public void delete(Long id, Authentication auth) {
        ThuPhiHoKhau khoan = repo.khoaTheoId(id)
                .filter(t -> t.getTrangThai() != TrangThaiThuPhi.DA_HUY)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy bản ghi thu phí với ID = " + id));

        List<GiaoDichThanhToan> giaoDichs = giaoDichRepo.findByThuPhiId(id);
        for (GiaoDichThanhToan gd : giaoDichs) {
            if (gd.getKenh() != KenhThanhToan.TIEN_MAT && gd.getTrangThai() == TrangThaiGiaoDich.THANH_CONG) {
                throw new BusinessException("Khoản này đã được thanh toán online nên không thể xóa");
            }
            if (gd.getKenh() != KenhThanhToan.TIEN_MAT && gd.getTrangThai() == TrangThaiGiaoDich.CHO) {
                throw new BusinessException("Đang có giao dịch online chờ kết quả, vui lòng thử lại sau");
            }
        }
        giaoDichs.stream().filter(gd -> gd.getTrangThai() == TrangThaiGiaoDich.THANH_CONG)
                .forEach(gd -> gd.setTrangThai(TrangThaiGiaoDich.DA_HUY));
        khoan.setTrangThai(TrangThaiThuPhi.DA_HUY);

        log.info("{} đã huỷ khoản thu id={}", auth.getName(), id);
    }

    /**
     * Thống kê thu phí
     */
    public Map<String, Object> getStats() {
        List<ThuPhiHoKhau> all = repo.findByTrangThaiNot(TrangThaiThuPhi.DA_HUY);
        
        long totalRecords = all.size();
        
        BigDecimal totalExpectedFee = all.stream()
                .map(t -> t.getTongPhi() != null ? t.getTongPhi() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        long paidCount = all.stream()
                .filter(t -> t.getTrangThai().daThu())
                .count();
        
        long unpaidCount = totalRecords - paidCount;
        
        long totalHouseholds = all.stream()
                .map(t -> t.getHoKhau().getId())
                .distinct()
                .count();
        
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRecords", totalRecords);
        stats.put("totalExpectedFee", totalExpectedFee);
        stats.put("totalHouseholds", totalHouseholds);
        stats.put("paidRecords", paidCount);
        stats.put("unpaidRecords", unpaidCount);
        
        return stats;
    }

    // ========================================
    // PRIVATE HELPER METHODS
    // ========================================

    private Optional<ThuPhiHoKhau> timKhoan(Long hoKhauId, Long dotThuPhiId) {
        return repo.findByHoKhauIdAndDotThuPhiIdAndTrangThaiNot(hoKhauId, dotThuPhiId, TrangThaiThuPhi.DA_HUY);
    }

    private ThuPhiHoKhau thuKhoanBatBuocMoi(HoKhau hoKhau, DotThuPhi dot, LocalDate ngayThu) {
        Set<Long> nguoi = nhanKhauRepo.nguoiPhaiTinhPhi(hoKhau.getId(), dot.getId(), ngayThu);
        if (nguoi.isEmpty()) {
            throw new BusinessException("Hộ " + hoKhau.getSoHoKhau() + " không có ai phải tính phí trong đợt này");
        }
        return taoKhoanBatBuoc(hoKhau, dot, nguoi);
    }

    private ThuPhiHoKhau taoKhoanBatBuoc(HoKhau hoKhau, DotThuPhi dot, Set<Long> nguoi) {
        long soThang = calculateMonths(dot.getNgayBatDau(), dot.getNgayKetThuc());
        return taoKhoan(hoKhau, dot, nguoi, calculateMandatoryAmount(nguoi.size(), dot.getDinhMuc(), soThang));
    }

    private ThuPhiHoKhau taoKhoan(HoKhau hoKhau, DotThuPhi dot, Set<Long> nguoi, BigDecimal soTien) {
        return repo.saveAndFlush(ThuPhiHoKhau.builder()
                .hoKhau(hoKhau)
                .dotThuPhi(dot)
                .soNguoi(nguoi.size())
                .nguoiTinhPhi(new HashSet<>(nguoi))
                .tongPhi(soTien)
                .trangThai(TrangThaiThuPhi.CHUA_NOP)
                .build());
    }

    /** Đợt đã kết thúc thì tính theo số người ở ngày cuối đợt. */
    private LocalDate ngayTinhSoNguoi(DotThuPhi dot) {
        LocalDate today = LocalDate.now();
        LocalDate end = dot.getNgayKetThuc();
        return end != null && today.isAfter(end) ? end : today;
    }

    private Map<Long, Set<Long>> nguoiTheoHo(DotThuPhi dot, LocalDate ngay) {
        return nhanKhauRepo.nguoiPhaiTinhPhi(dot.getId(), ngay).stream()
                .collect(Collectors.groupingBy(NhanKhauRepository.NguoiCuaHo::getHoKhauId,
                        Collectors.mapping(NhanKhauRepository.NguoiCuaHo::getId, Collectors.toSet())));
    }

    /**
     * Chuẩn hóa và validate số tiền tự nguyện do người dùng nhập.
     */
    private BigDecimal normalizeVoluntaryAmount(BigDecimal rawAmount) {
        if (rawAmount == null) {
            throw new BadRequestException("Tổng phí tự nguyện phải lớn hơn 0!");
        }

        BigDecimal normalized = rawAmount.setScale(2, RoundingMode.HALF_UP);

        if (normalized.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Tổng phí tự nguyện phải lớn hơn 0!");
        }

        return normalized;
    }

    private BigDecimal calculateMandatoryAmount(int numberOfPeople, BigDecimal dinhMuc, long soThang) {
        if (dinhMuc == null || numberOfPeople <= 0 || soThang <= 0) {
            return BigDecimal.ZERO;
        }
        return dinhMuc
                .multiply(BigDecimal.valueOf(numberOfPeople))
                .multiply(BigDecimal.valueOf(soThang))
                .setScale(0, RoundingMode.HALF_UP) // VNPAY chỉ nhận số tiền tròn đồng
                .setScale(2);
    }

    private long calculateMonths(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return 1L;
        }
        YearMonth startMonth = YearMonth.from(start);
        YearMonth endMonth = YearMonth.from(end);
        long months = ChronoUnit.MONTHS.between(startMonth, endMonth) + 1;
        return Math.max(months, 1L);
    }

    private BigDecimal calculatePercentage(long numerator, long denominator) {
        if (denominator == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(numerator)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateRatio(BigDecimal numerator, BigDecimal denominator) {
        if (denominator == null || denominator.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal safeNumerator = numerator == null ? BigDecimal.ZERO : numerator;
        return safeNumerator.multiply(BigDecimal.valueOf(100))
                .divide(denominator, 2, RoundingMode.HALF_UP);
    }

    /**
     * Validate ngày thu phí phải nằm trong khoảng đợt thu phí
     */
    private void validatePaymentDate(LocalDate ngayThu, DotThuPhi dotThuPhi) {
        if (ngayThu == null) {
            throw new BadRequestException("Vui lòng nhập ngày thu!");
        }

        LocalDate ngayBatDau = dotThuPhi.getNgayBatDau();
        LocalDate ngayKetThuc = dotThuPhi.getNgayKetThuc();
        
        if (ngayBatDau != null && ngayThu.isBefore(ngayBatDau)) {
            throw new BadRequestException(String.format(
                    "Đợt thu phí '%s' chưa bắt đầu. Ngày thu phải từ %s trở đi.",
                    dotThuPhi.getTenDot(), ngayBatDau));
        }
        
        if (ngayKetThuc != null && ngayThu.isAfter(ngayKetThuc)) {
            throw new BadRequestException(String.format(
                    "Đợt thu phí '%s' đã kết thúc vào %s. Không thể ghi nhận thanh toán sau ngày này.",
                    dotThuPhi.getTenDot(), ngayKetThuc));
        }
    }

    /**
     * Lấy thông tin người dùng hiện tại
     */
    private TaiKhoan getCurrentUser(Authentication auth) {
        return taiKhoanRepo.findByTenDangNhap(auth.getName())
                .orElseThrow(() -> new BadRequestException("Không tìm thấy thông tin người dùng hiện tại"));
    }

    /**
     * Chuyển đổi Entity -> Response DTO
     */
    private ThuPhiHoKhauResponseDto toResponseDto(ThuPhiHoKhau entity) {
        long soThang = calculateMonths(
            entity.getDotThuPhi().getNgayBatDau(),
            entity.getDotThuPhi().getNgayKetThuc());

        return ThuPhiHoKhauResponseDto.builder()
                .id(entity.getId())
                .hoKhauId(entity.getHoKhau().getId())
                .soHoKhau(entity.getHoKhau().getSoHoKhau())
                .tenChuHo(entity.getHoKhau().getTenChuHo())
                .dotThuPhiId(entity.getDotThuPhi().getId())
                .tenDot(entity.getDotThuPhi().getTenDot())
            .loaiThuPhi(entity.getDotThuPhi().getLoai())
                .soNguoi(entity.getSoNguoi())
            .soThang(soThang)
            .tongPhi(entity.getTongPhi())
                .trangThai(entity.getTrangThai())
                .ngayThu(entity.getNgayThu())
                .ghiChu(entity.getGhiChu())
                .build();
    }
}
