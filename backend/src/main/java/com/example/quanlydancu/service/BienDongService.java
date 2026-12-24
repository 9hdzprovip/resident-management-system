package com.example.quanlydancu.service;

import com.example.quanlydancu.dto.response.BienDongResponseDto;
import com.example.quanlydancu.dto.response.TrangDto;
import com.example.quanlydancu.entity.BienDong;
import com.example.quanlydancu.enums.BienDongType;
import com.example.quanlydancu.exception.BadRequestException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.repository.BienDongRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BienDongService {

    private static final int KICH_THUOC_TOI_DA = 100;

    private final BienDongRepository bienDongRepository;

    /** @param trang đếm từ 1 */
    @Transactional(readOnly = true)
    public TrangDto<BienDongResponseDto> getTrang(int trang, int kichThuoc) {
        if (trang < 1 || kichThuoc < 1 || kichThuoc > KICH_THUOC_TOI_DA) {
            throw new BadRequestException("Trang phải từ 1, mỗi trang từ 1 đến " + KICH_THUOC_TOI_DA + " dòng");
        }
        Sort moiNhatTruoc = Sort.by(Sort.Direction.DESC, "thoiGian", "id");
        return TrangDto.tu(bienDongRepository.findAll(PageRequest.of(trang - 1, kichThuoc, moiNhatTruoc)), this::toResponseDto);
    }

    @Transactional(readOnly = true)
    public BienDongResponseDto getByIdDto(Long id) {
        BienDong entity = bienDongRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy biến động với id = " + id));
        return toResponseDto(entity);
    }

    @Transactional
    public BienDong log(BienDongType type, String noiDung, Long hoKhauId, Long nhanKhauId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        BienDong entity = BienDong.builder()
                .nguoiThucHien(auth == null ? null : auth.getName())
                .loai(type)
                .noiDung(noiDung)
                .thoiGian(LocalDateTime.now())
                .hoKhauId(hoKhauId)
                .nhanKhauId(nhanKhauId)
                .build();
        return bienDongRepository.save(entity);
    }

    private BienDongResponseDto toResponseDto(BienDong entity) {
        return BienDongResponseDto.builder()
                .id(entity.getId())
                .loai(entity.getLoai() != null ? entity.getLoai().name() : null)
                .noiDung(entity.getNoiDung())
                .thoiGian(entity.getThoiGian())
                .nguoiThucHien(entity.getNguoiThucHien())
                .hoKhauId(entity.getHoKhauId())
                .soHoKhau(entity.getHoKhau() == null ? null : entity.getHoKhau().getSoHoKhau())
                .nhanKhauId(entity.getNhanKhauId())
                .tenNhanKhau(entity.getNhanKhau() == null ? null : entity.getNhanKhau().getHoTen())
                .build();
    }
}
