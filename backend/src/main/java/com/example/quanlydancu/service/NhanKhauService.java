package com.example.quanlydancu.service;

import com.example.quanlydancu.dto.request.DangKyTamTruTamVangRequestDto;
import com.example.quanlydancu.dto.request.NhanKhauRequestDto;
import com.example.quanlydancu.dto.request.NhanKhauUpdateDto;
import com.example.quanlydancu.dto.response.NhanKhauResponseDto;
import com.example.quanlydancu.entity.NhanKhau;
import com.example.quanlydancu.enums.BienDongType;
import com.example.quanlydancu.exception.BadRequestException;
import com.example.quanlydancu.exception.BusinessException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.repository.HoKhauRepository;
import com.example.quanlydancu.repository.NhanKhauRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class NhanKhauService {
    private final HoKhauRepository hoKhauRepo;
    private final NhanKhauRepository nhanKhauRepo;
    private final BienDongService bienDongService;


    // ========== DTO-based methods ==========

    // Lấy tất cả nhân khẩu (DTO)
    public List<NhanKhauResponseDto> getAll() {
        return nhanKhauRepo.findByNgayXoaIsNullOrderByIdAsc().stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    // Lấy nhân khẩu theo id (DTO)
    public NhanKhauResponseDto getById(Long id) {
        NhanKhau nk = nhanKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu id = " + id));
        return toResponseDTO(nk);
    }
    // Lấy tất cả nhân khẩu theo ID hộ khẩu (DTO)
    public List<NhanKhauResponseDto> getAllByHoKhauId(Long id) {
        if (id == null) {
            return java.util.Collections.emptyList();
        }

        List<NhanKhau> nhanKhaus = nhanKhauRepo.findByHoKhauIdAndNgayXoaIsNullOrderByIdAsc(id);
        return nhanKhaus.stream().map(this::toResponseDTO).collect(Collectors.toList());
    }

    /** Gom nhân khẩu theo hộ trong một truy vấn, dùng khi liệt kê nhiều hộ. */
    public Map<Long, List<NhanKhauResponseDto>> getAllGroupedByHoKhau() {
        return nhanKhauRepo.findByNgayXoaIsNullOrderByIdAsc().stream()
                .filter(nk -> nk.getHoKhauId() != null)
                .map(this::toResponseDTO)
                .collect(Collectors.groupingBy(NhanKhauResponseDto::getHoKhauId));
    }

    // Thêm nhân khẩu mới (DTO)
    @Transactional
    public NhanKhauResponseDto create(NhanKhauRequestDto dto, Authentication auth) {
        if (dto.getHoKhauId() == null) {
            throw new BadRequestException("Hộ khẩu không được để trống");
        }
        if (!hoKhauRepo.existsByIdAndNgayXoaIsNull(dto.getHoKhauId())) {
            throw new NotFoundException("Không tìm thấy hộ khẩu id = " + dto.getHoKhauId());
        }
        
        // Kiểm tra CCCD không trùng lặp
        if (dto.getCmndCccd() != null && !dto.getCmndCccd().isEmpty()) {
            if (nhanKhauRepo.existsByCmndCccdAndNgayXoaIsNull(dto.getCmndCccd())) {
                throw new BadRequestException("Căn cước công dân đã tồn tại");
            }
        }
        
        // CCCD validation based on age
        validateCccdByAge(dto.getNgaySinh(), dto.getCmndCccd(), dto.getNgayCap(), dto.getNoiCap());

        NhanKhau nk = NhanKhau.builder()
                .hoTen(dto.getHoTen())
                .ngaySinh(dto.getNgaySinh())
                .gioiTinh(dto.getGioiTinh())
                .danToc(dto.getDanToc())
                .quocTich(dto.getQuocTich())
                .queQuan(dto.getQueQuan())
                .ngheNghiep(dto.getNgheNghiep())
                .cmndCccd(dto.getCmndCccd())
                .ngayCap(dto.getNgayCap())
                .noiCap(dto.getNoiCap())
                .quanHeChuHo(dto.getQuanHeChuHo())
                .ghiChu(dto.getGhiChu())
                .hoKhauId(dto.getHoKhauId())
                .trangThai("THUONG_TRU")
                .build();

        NhanKhau saved = nhanKhauRepo.save(nk);
        
        bienDongService.log(
            BienDongType.THEM_MOI_THONG_TIN,
            "Tạo nhân khẩu mới: " + saved.getHoTen(),
            saved.getHoKhauId(),
            saved.getId());

        
        return toResponseDTO(saved);
    }

    // Cập nhật nhân khẩu (DTO) - PARTIAL UPDATE SUPPORT
    @Transactional
    public NhanKhauResponseDto update(Long id, NhanKhauUpdateDto dto, Authentication auth) {

        NhanKhau existing = nhanKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu id = " + id));
        Long oldHoKhauId = existing.getHoKhauId();

        if (dto.getCmndCccd() != null && !dto.getCmndCccd().isEmpty()
                && nhanKhauRepo.existsByCmndCccdAndIdNotAndNgayXoaIsNull(dto.getCmndCccd(), id)) {
            throw new BadRequestException("Căn cước công dân đã tồn tại");
        }
        if (dto.getHoKhauId() != null && !hoKhauRepo.existsByIdAndNgayXoaIsNull(dto.getHoKhauId())) {
            throw new NotFoundException("Không tìm thấy hộ khẩu id = " + dto.getHoKhauId());
        }

        boolean changed = false;
        List<Consumer<NhanKhau>> pendingLogs = new ArrayList<>();

        // CCCD validation if ngaySinh is being updated
        LocalDate finalNgaySinh = dto.getNgaySinh() != null ? dto.getNgaySinh() : existing.getNgaySinh();
        String finalCmndCccd = dto.getCmndCccd() != null ? dto.getCmndCccd() : existing.getCmndCccd();
        LocalDate finalNgayCap = dto.getNgayCap() != null ? dto.getNgayCap() : existing.getNgayCap();
        String finalNoiCap = dto.getNoiCap() != null ? dto.getNoiCap() : existing.getNoiCap();
        
        // Validate CCCD based on age
        validateCccdByAge(finalNgaySinh, finalCmndCccd, finalNgayCap, finalNoiCap);

        // Cập nhật các trường thông tin cá nhân
        if (dto.getHoTen() != null && !Objects.equals(existing.getHoTen(), dto.getHoTen())) {
            String oldVal = existing.getHoTen();
            String newVal = dto.getHoTen();
            existing.setHoTen(newVal);
            changed = true;
            addChangeLog(pendingLogs, "họ tên", oldVal, newVal);
        }
        if (dto.getNgaySinh() != null && !Objects.equals(existing.getNgaySinh(), dto.getNgaySinh())) {
            LocalDate oldVal = existing.getNgaySinh();
            LocalDate newVal = dto.getNgaySinh();
            existing.setNgaySinh(newVal);
            changed = true;
            addChangeLog(pendingLogs, "ngày sinh", oldVal, newVal);
        }
        if (dto.getGioiTinh() != null && !Objects.equals(existing.getGioiTinh(), dto.getGioiTinh())) {
            String oldVal = existing.getGioiTinh();
            String newVal = dto.getGioiTinh();
            existing.setGioiTinh(newVal);
            changed = true;
            addChangeLog(pendingLogs, "giới tính", oldVal, newVal);
        }
        if (dto.getDanToc() != null && !Objects.equals(existing.getDanToc(), dto.getDanToc())) {
            String oldVal = existing.getDanToc();
            String newVal = dto.getDanToc();
            existing.setDanToc(newVal);
            changed = true;
            addChangeLog(pendingLogs, "dân tộc", oldVal, newVal);
        }
        if (dto.getQuocTich() != null && !Objects.equals(existing.getQuocTich(), dto.getQuocTich())) {
            String oldVal = existing.getQuocTich();
            String newVal = dto.getQuocTich();
            existing.setQuocTich(newVal);
            changed = true;
            addChangeLog(pendingLogs, "quốc tịch", oldVal, newVal);
        }
        if (dto.getQueQuan() != null && !Objects.equals(existing.getQueQuan(), dto.getQueQuan())) {
            String oldVal = existing.getQueQuan();
            String newVal = dto.getQueQuan();
            existing.setQueQuan(newVal);
            changed = true;
            addChangeLog(pendingLogs, "quê quán", oldVal, newVal);
        }
        if (dto.getNgheNghiep() != null && !Objects.equals(existing.getNgheNghiep(), dto.getNgheNghiep())) {
            String oldVal = existing.getNgheNghiep();
            String newVal = dto.getNgheNghiep();
            existing.setNgheNghiep(newVal);
            changed = true;
            addChangeLog(pendingLogs, "nghề nghiệp", oldVal, newVal);
        }
        if (dto.getCmndCccd() != null && !Objects.equals(existing.getCmndCccd(), dto.getCmndCccd())) {
            String oldVal = existing.getCmndCccd();
            String newVal = dto.getCmndCccd();
            existing.setCmndCccd(newVal);
            changed = true;
            addChangeLog(pendingLogs, "CMND/CCCD", Cccd.che(oldVal), Cccd.che(newVal));
        }
        if (dto.getNgayCap() != null && !Objects.equals(existing.getNgayCap(), dto.getNgayCap())) {
            LocalDate oldVal = existing.getNgayCap();
            LocalDate newVal = dto.getNgayCap();
            existing.setNgayCap(newVal);
            changed = true;
            addChangeLog(pendingLogs, "ngày cấp CMND/CCCD", oldVal, newVal);
        }
        if (dto.getNoiCap() != null && !Objects.equals(existing.getNoiCap(), dto.getNoiCap())) {
            String oldVal = existing.getNoiCap();
            String newVal = dto.getNoiCap();
            existing.setNoiCap(newVal);
            changed = true;
            addChangeLog(pendingLogs, "nơi cấp CMND/CCCD", oldVal, newVal);
        }
        if (dto.getQuanHeChuHo() != null && !Objects.equals(existing.getQuanHeChuHo(), dto.getQuanHeChuHo())) {
            String oldVal = existing.getQuanHeChuHo();
            String newVal = dto.getQuanHeChuHo();
            existing.setQuanHeChuHo(newVal);
            changed = true;
            addChangeLog(pendingLogs, "quan hệ với chủ hộ", oldVal, newVal);
        }
        if (dto.getGhiChu() != null && !Objects.equals(existing.getGhiChu(), dto.getGhiChu())) {
            String oldVal = existing.getGhiChu();
            String newVal = dto.getGhiChu();
            existing.setGhiChu(newVal);
            changed = true;
            addChangeLog(pendingLogs, "ghi chú", oldVal, newVal);
        }
        if (dto.getHoKhauId() != null && !Objects.equals(existing.getHoKhauId(), dto.getHoKhauId())) {
            Long newHoKhauId = dto.getHoKhauId();
            existing.setHoKhauId(newHoKhauId);
            changed = true;
            final String citizenName = existing.getHoTen();
            pendingLogs.add(nk -> bienDongService.log(
                    BienDongType.CHUYEN_DI,
                    String.format("Nhân khẩu %s chuyển khỏi hộ %s", citizenName, oldHoKhauId),
                    oldHoKhauId,
                    nk.getId()));
            pendingLogs.add(nk -> bienDongService.log(
                    BienDongType.CHUYEN_DEN,
                    String.format("Nhân khẩu %s chuyển đến hộ %s", citizenName, newHoKhauId),
                    newHoKhauId,
                    nk.getId()));
        }

        if (!changed) {
            throw new BusinessException("Không có gì để thay đổi");
        }

        NhanKhau saved = nhanKhauRepo.save(existing);

        pendingLogs.forEach(callback -> callback.accept(saved));

        return toResponseDTO(saved);
    }

    // Xóa nhân khẩu
    @Transactional
    public void delete(Long id, Authentication auth) {

        NhanKhau nk = nhanKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu id = " + id));
        
        Long hoKhauId = nk.getHoKhauId();

        BienDongType deletionType = "Đã mất".equalsIgnoreCase(nk.getGhiChu())
            ? BienDongType.KHAI_TU
            : BienDongType.THAY_DOI_THONG_TIN;
        String content = deletionType == BienDongType.KHAI_TU
            ? "Xóa hồ sơ nhân khẩu đã qua đời: " + nk.getHoTen()
            : "Xóa nhân khẩu " + nk.getHoTen();
        bienDongService.log(deletionType, content, hoKhauId, nk.getId());

        nk.setNgayXoa(LocalDateTime.now());
        nhanKhauRepo.save(nk);
    }

    // --- TẠM TRÚ ---
    @Transactional
    public NhanKhauResponseDto dangKyTamTru(Long id, DangKyTamTruTamVangRequestDto dto, Authentication auth) {
        if (!dto.getNgayBatDau().isBefore(dto.getNgayKetThuc())) {
            throw new BadRequestException("Ngày bắt đầu phải bé hơn ngày kết thúc");
        }

        NhanKhau nk = nhanKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu"));

        nk.setTamTruTu(dto.getNgayBatDau());
        nk.setTamTruDen(dto.getNgayKetThuc());
        nk.setTrangThai("TAM_TRU");

        String content = "Đăng ký tạm trú cho " + nk.getHoTen()
            + " từ " + dto.getNgayBatDau()
            + (dto.getNgayKetThuc() != null ? " đến " + dto.getNgayKetThuc() : "")
            + (dto.getLyDo() != null ? " - Lý do: " + dto.getLyDo() : "");
        bienDongService.log(BienDongType.TAM_TRU, content, nk.getHoKhauId(), nk.getId());

        NhanKhau saved = nhanKhauRepo.save(nk);

        return toResponseDTO(saved);
    }

    @Transactional
    public void huyTamTru(Long id, Authentication auth) {
        NhanKhau existing = nhanKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu id = " + id));
        existing.setTamTruTu(null);
        existing.setTamTruDen(null);
        existing.setTrangThai("THUONG_TRU");

        bienDongService.log(
            BienDongType.HUY_TAM_TRU,
            "Hủy tạm trú cho " + existing.getHoTen(),
            existing.getHoKhauId(),
            existing.getId());
        nhanKhauRepo.save(existing);

    }


    // --- TẠM VẮNG ---
    @Transactional
    public NhanKhauResponseDto dangKyTamVang(Long id, DangKyTamTruTamVangRequestDto dto, Authentication auth) {
        if (!dto.getNgayBatDau().isBefore(dto.getNgayKetThuc())) {
            throw new BadRequestException("Ngày bắt đầu phải bé hơn ngày kết thúc");
        }

        NhanKhau nk = nhanKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu"));

        nk.setTamVangTu(dto.getNgayBatDau());
        nk.setTamVangDen(dto.getNgayKetThuc());
        nk.setTrangThai("TAM_VANG");

        String content = "Đăng ký tạm vắng cho " + nk.getHoTen()
            + " từ " + dto.getNgayBatDau()
            + (dto.getNgayKetThuc() != null ? " đến " + dto.getNgayKetThuc() : "")
            + (dto.getLyDo() != null ? " - Lý do: " + dto.getLyDo() : "");
        bienDongService.log(BienDongType.TAM_VANG, content, nk.getHoKhauId(), nk.getId());

        NhanKhau saved = nhanKhauRepo.save(nk);

        return toResponseDTO(saved);
    }

    @Transactional
    public void huyTamVang(Long id, Authentication auth) {
        NhanKhau existing = nhanKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu id = " + id));
        existing.setTamVangTu(null);
        existing.setTamVangDen(null);
        existing.setTrangThai("THUONG_TRU");

        bienDongService.log(
            BienDongType.HUY_TAM_VANG,
            "Kết thúc tạm vắng cho " + existing.getHoTen(),
            existing.getHoKhauId(),
            existing.getId());
        nhanKhauRepo.save(existing);
    }

    // --- HẾT HẠN ---
    /**
     * Đưa người đã hết hạn tạm trú, tạm vắng về trạng thái đúng. Giữ nguyên các ngày đã đăng ký, vì đợt thu
     * đã kết thúc vẫn tính số người theo ngày cuối đợt.
     *
     * @return số người đã đổi trạng thái
     */
    @Transactional
    public int xuLyHetHan(LocalDate nay) {
        List<NhanKhau> hetHan = nhanKhauRepo.hetHanCuTru(nay);
        for (NhanKhau nk : hetHan) {
            boolean tamVang = "TAM_VANG".equals(nk.getTrangThai());
            LocalDate den = tamVang ? nk.getTamVangDen() : nk.getTamTruDen();
            // Người tạm trú đi vắng rồi về thì vẫn là tạm trú, nếu còn hạn
            boolean conTamTru = tamVang && nk.getTamTruDen() != null && !nk.getTamTruDen().isBefore(nay);
            nk.setTrangThai(conTamTru ? "TAM_TRU" : "THUONG_TRU");
            bienDongService.log(
                tamVang ? BienDongType.HUY_TAM_VANG : BienDongType.HUY_TAM_TRU,
                String.format("%s của %s tự hết hạn (đến %s)", tamVang ? "Tạm vắng" : "Tạm trú", nk.getHoTen(), den),
                nk.getHoKhauId(),
                nk.getId());
        }
        return hetHan.size();
    }

    // --- KHAI TỬ ---
    @Transactional
    public NhanKhauResponseDto khaiTu(Long id, String lyDo, Authentication auth) {
        NhanKhau nk = nhanKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy nhân khẩu"));

        nk.setGhiChu("Đã mất");
        nk.setTamTruTu(null);
        nk.setTamTruDen(null);
        nk.setTamVangTu(null);
        nk.setTamVangDen(null);
        nk.setTrangThai("KHAI_TU");

        String content = "Khai tử: " + nk.getHoTen() + (lyDo != null ? " - Lý do: " + lyDo : "");
        bienDongService.log(BienDongType.KHAI_TU, content, nk.getHoKhauId(), nk.getId());

        NhanKhau saved = nhanKhauRepo.save(nk);

        return toResponseDTO(saved);
    }

    // Tìm theo tên. Người được xem CCCD đầy đủ thì tìm được cả theo CCCD, người khác thì không để tránh dò từng số
    public java.util.List<com.example.quanlydancu.entity.NhanKhau> searchByName(String keyword) {
        if (keyword == null || keyword.isBlank()) return java.util.Collections.emptyList();
        return nhanKhauRepo.timTheoTenHoacCccd(keyword.trim(), Cccd.duocXemDayDu());
    }
    public List<NhanKhauResponseDto> searchDtoByName(String keyword) {
        return searchByName(keyword).stream()
                .map(this::toResponseDTO)
                .toList();
    }


    // Thống kê giới tính (toàn bộ)
    public java.util.Map<String, Object> statsGender() {
        var rows = nhanKhauRepo.countByGioiTinh();
        long total = 0;
        java.util.Map<String, Long> byGender = new java.util.LinkedHashMap<>();
        for (var r : rows) {
            String k = r.getGioiTinh() == null ? "Không xác định" : r.getGioiTinh();
            byGender.put(k, r.getTotal());
            total += r.getTotal();
        }
        java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
        out.put("total", total);
        out.put("byGender", byGender);
        return out;
    }

    // Thống kê theo tuổi: thiếu nhi / đi làm / về hưu
    public Map<String, Object> statsByAge() {

        LocalDate now = LocalDate.now();

        long diHoc = 0;
        long diLam = 0;
        long veHuu = 0;

        List<NhanKhau> all = nhanKhauRepo.findByNgayXoaIsNullOrderByIdAsc();

        for (NhanKhau nk : all) {
            if (nk.getNgaySinh() == null) continue;

            int age = java.time.Period.between(nk.getNgaySinh(), now).getYears();

            if (age <= 16) {
                diHoc++;
            } else if (age < 60) {
                diLam++;
            } else {
                veHuu++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", all.size());

        result.put("diHoc", Map.of(
                "label", "Đi học (≤16 tuổi)",
                "soNguoi", diHoc
        ));
        result.put("diLam", Map.of(
                "label", "Đi làm (17–59 tuổi)",
                "soNguoi", diLam
        ));
        result.put("veHuu", Map.of(
                "label", "Về hưu (≥60 tuổi)",
                "soNguoi", veHuu
        ));

        return result;
    }

    // --- helper ---

    private void addChangeLog(List<Consumer<NhanKhau>> pendingLogs, String fieldLabel, Object oldValue, Object newValue) {
        final String message = formatChange(fieldLabel, oldValue, newValue);
        pendingLogs.add(nk -> bienDongService.log(
                BienDongType.THAY_DOI_THONG_TIN,
                message,
                nk.getHoKhauId(),
                nk.getId()));
    }

    private String formatChange(String fieldLabel, Object oldValue, Object newValue) {
        return String.format("Cập nhật %s: '%s' → '%s'",
                fieldLabel,
                formatValue(oldValue),
                formatValue(newValue));
    }

    private String formatValue(Object value) {
        return value == null ? "" : value.toString();
    }

    /**
     * Validate CCCD fields based on age
     * - If age < 14: all CCCD fields must be null/empty
     * - If age >= 14: all CCCD fields required, ngayCap must be >= ngaySinh + 14 years and <= today
     */
    public static void validateCccdByAge(LocalDate ngaySinh, String cmndCccd, LocalDate ngayCap, String noiCap) {
        if (ngaySinh == null) {
            throw new BadRequestException("Ngày sinh không được để trống");
        }

        LocalDate today = LocalDate.now();
        int age = java.time.Period.between(ngaySinh, today).getYears();
        
        boolean hasCccdData = (cmndCccd != null && !cmndCccd.trim().isEmpty()) ||
                              (ngayCap != null) ||
                              (noiCap != null && !noiCap.trim().isEmpty());

        if (age < 14) {
            // Under 14: CCCD fields must be empty
            if (hasCccdData) {
                throw new BadRequestException(
                    "Người dưới 14 tuổi không được cấp CMND/CCCD. " +
                    "Vui lòng để trống các trường: CMND/CCCD, Ngày cấp, Nơi cấp"
                );
            }
        } else {
            // Age >= 14: All CCCD fields required
            if (cmndCccd == null || cmndCccd.trim().isEmpty()) {
                throw new BadRequestException("Người từ 14 tuổi trở lên phải có CMND/CCCD");
            }
            if (ngayCap == null) {
                throw new BadRequestException("Người từ 14 tuổi trở lên phải có ngày cấp CMND/CCCD");
            }
            if (noiCap == null || noiCap.trim().isEmpty()) {
                throw new BadRequestException("Người từ 14 tuổi trở lên phải có nơi cấp CMND/CCCD");
            }
            
            // Validate CMND/CCCD format (9-12 digits)
            if (!cmndCccd.matches("\\d{9,12}")) {
                throw new BadRequestException("CMND/CCCD phải có 9-12 chữ số");
            }
            
            // Validate ngayCap >= ngaySinh + 14 years
            LocalDate minIssuanceDate = ngaySinh.plusYears(14);
            if (ngayCap.isBefore(minIssuanceDate)) {
                throw new BadRequestException(
                    "Ngày cấp CMND/CCCD phải sau ngày sinh ít nhất 14 năm (từ " + 
                    minIssuanceDate + " trở đi)"
                );
            }
            
            // Validate ngayCap <= today
            if (ngayCap.isAfter(today)) {
                throw new BadRequestException("Ngày cấp CMND/CCCD không được là ngày trong tương lai");
            }
        }
    }

    // Mapper: Entity -> Response DTO
    private NhanKhauResponseDto toResponseDTO(NhanKhau nk) {
        
        return NhanKhauResponseDto.builder()
                .id(nk.getId())
                .hoTen(nk.getHoTen())
                .ngaySinh(nk.getNgaySinh())
                .gioiTinh(nk.getGioiTinh())
                .danToc(nk.getDanToc())
                .quocTich(nk.getQuocTich())
                .queQuan(nk.getQueQuan())
                .ngheNghiep(nk.getNgheNghiep())
                .cmndCccd(Cccd.theoVaiTro(nk.getCmndCccd()))
                .ngayCap(nk.getNgayCap())
                .noiCap(nk.getNoiCap())
                .quanHeChuHo(nk.getQuanHeChuHo())
                .ghiChu(nk.getGhiChu())
                .tamVangTu(nk.getTamVangTu())
                .tamVangDen(nk.getTamVangDen())
                .tamTruTu(nk.getTamTruTu())
                .tamTruDen(nk.getTamTruDen())
                .trangThaiHienTai(nk.getTrangThai())
                .hoKhauId(nk.getHoKhauId())
                .build();
    }
}
