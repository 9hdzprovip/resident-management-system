package com.example.quanlydancu.service;

import com.example.quanlydancu.dto.request.HoKhauRequestDto;
import com.example.quanlydancu.dto.request.HoKhauUpdateDto;
import com.example.quanlydancu.dto.response.HoKhauResponseDto;
import com.example.quanlydancu.dto.response.NhanKhauResponseDto;
import com.example.quanlydancu.enums.BienDongType;
import com.example.quanlydancu.entity.HoKhau;
import com.example.quanlydancu.exception.BusinessException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.repository.HoKhauRepository;
import com.example.quanlydancu.repository.NhanKhauRepository;
import com.example.quanlydancu.repository.TaiKhoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HoKhauService {

    private final HoKhauRepository hoKhauRepo;
    private final NhanKhauRepository nhanKhauRepo;
    private final TaiKhoanRepository taiKhoanRepo;
    private final NhanKhauService nhanKhauService;
    private final BienDongService bienDongService;

    // ========== DTO-based methods ==========

    // Lấy tất cả hộ khẩu (DTO) - ordered by soHoKhau for stable UI display
    public List<HoKhauResponseDto> getAll() {
        Map<Long, List<NhanKhauResponseDto>> theoHo = nhanKhauService.getAllGroupedByHoKhau();
        return hoKhauRepo.findByNgayXoaIsNullOrderByIdAsc().stream()
                .map(hk -> toResponseDto(hk, theoHo.getOrDefault(hk.getId(), List.of())))
                .collect(Collectors.toList());
    }

    // Lấy hộ khẩu theo id (DTO)
    public HoKhauResponseDto getById(Long id) {
        HoKhau hk = hoKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ khẩu id = " + id));
        return toResponseDto(hk);
    }

    // Thêm hộ khẩu mới (DTO)
    @Transactional
    public HoKhauResponseDto create(HoKhauRequestDto dto, Authentication auth) {
        // Kiểm tra trùng số hộ khẩu
        if (hoKhauRepo.existsBySoHoKhauAndNgayXoaIsNull(dto.getSoHoKhau())) {
            throw new BusinessException("Số hộ khẩu " + dto.getSoHoKhau() + " đã tồn tại");
        }
        HoKhau hk = HoKhau.builder()
                .soHoKhau(dto.getSoHoKhau())
                .tenChuHo(dto.getTenChuHo())
                .diaChi(dto.getDiaChi())
            .ngayTao(LocalDate.now())
                .build();

        HoKhau saved = hoKhauRepo.save(hk);
        
        bienDongService.log(
            BienDongType.THEM_MOI_THONG_TIN,
            "Tạo hộ khẩu mới: " + saved.getSoHoKhau(),
            saved.getId(),
            null);
        
        return toResponseDto(saved);
    }

    // Cập nhật hộ khẩu (DTO) - PARTIAL UPDATE SUPPORT
    // Note: soHoKhau is immutable and cannot be updated
    @Transactional
    public HoKhauResponseDto update(Long id, HoKhauUpdateDto dto, Authentication auth) {
        HoKhau existing = hoKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ khẩu id = " + id));
        
        boolean changed = false;
        List<Runnable> pendingLogs = new ArrayList<>();
        final Long hoKhauId = existing.getId();

        // Cập nhật tên chủ hộ (only if provided)
        if (dto.getTenChuHo() != null && !Objects.equals(existing.getTenChuHo(), dto.getTenChuHo())) {
            String oldVal = existing.getTenChuHo();
            String newVal = dto.getTenChuHo();
            existing.setTenChuHo(dto.getTenChuHo());
            changed = true;
            pendingLogs.add(() -> bienDongService.log(
                BienDongType.THAY_DOI_THONG_TIN,
                String.format("Đổi chủ hộ: %s → %s", oldVal, newVal),
                hoKhauId,
                null));
        }

        // Cập nhật địa chỉ (only if provided)
        if (dto.getDiaChi() != null && !Objects.equals(existing.getDiaChi(), dto.getDiaChi())) {
            String oldVal = existing.getDiaChi();
            String newVal = dto.getDiaChi();
            existing.setDiaChi(dto.getDiaChi());
            changed = true;
            pendingLogs.add(() -> bienDongService.log(
                BienDongType.THAY_DOI_THONG_TIN,
                String.format("Cập nhật địa chỉ hộ khẩu: '%s' → '%s'",
                    oldVal == null ? "" : oldVal,
                    newVal == null ? "" : newVal),
                hoKhauId,
                null));
        }

        if (!changed) {
            throw new BusinessException("Không có gì để thay đổi");
        }

        HoKhau saved = hoKhauRepo.save(existing);

        pendingLogs.forEach(Runnable::run);
        
        return toResponseDto(saved);
    }

    // Mapper: Entity -> Response DTO
    private HoKhauResponseDto toResponseDto(HoKhau hk) {
        return toResponseDto(hk, nhanKhauService.getAllByHoKhauId(hk.getId()));
    }

    private HoKhauResponseDto toResponseDto(HoKhau hk, List<NhanKhauResponseDto> listNhanKhauDto) {
        return HoKhauResponseDto.builder()
                .id(hk.getId())
                .soHoKhau(hk.getSoHoKhau())
                .tenChuHo(hk.getTenChuHo())
                .diaChi(hk.getDiaChi())
                .ngayTao(hk.getNgayTao())
                .soThanhVien(listNhanKhauDto.size())
                .listNhanKhau(listNhanKhauDto)
                .build();
    }

    // Xóa hộ khẩu
    @Transactional
    public void delete(Long id, Authentication auth) {
        HoKhau hk = hoKhauRepo.findByIdAndNgayXoaIsNull(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ khẩu id = " + id));

        LocalDateTime now = LocalDateTime.now();
        hk.setNgayXoa(now);
        nhanKhauRepo.findByHoKhauIdAndNgayXoaIsNullOrderByIdAsc(id).forEach(nk -> nk.setNgayXoa(now));
        // Số hộ khẩu được dùng lại sau khi xoá, nên không giữ tài khoản mang tên đó
        taiKhoanRepo.deleteByHoKhauId(id);
        bienDongService.log(BienDongType.THAY_DOI_THONG_TIN, "Xóa hộ khẩu " + hk.getSoHoKhau(), id, null);
    }
}
