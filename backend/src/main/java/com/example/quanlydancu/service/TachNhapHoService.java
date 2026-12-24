package com.example.quanlydancu.service;

import com.example.quanlydancu.dto.request.NhapHoRequestDto;
import com.example.quanlydancu.dto.request.TachHoRequestDto;
import com.example.quanlydancu.dto.request.ThanhVienChuyenHoDto;
import com.example.quanlydancu.dto.response.HoKhauResponseDto;
import com.example.quanlydancu.entity.HoKhau;
import com.example.quanlydancu.entity.NhanKhau;
import com.example.quanlydancu.enums.BienDongType;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.exception.BadRequestException;
import com.example.quanlydancu.exception.BusinessException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.repository.HoKhauRepository;
import com.example.quanlydancu.repository.NhanKhauRepository;
import com.example.quanlydancu.repository.TaiKhoanRepository;
import com.example.quanlydancu.repository.ThuPhiHoKhauRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Tách hộ và nhập hộ. Dòng hộ khẩu bị khoá trong lúc xử lý để hai thao tác cùng lúc không chuyển trùng người.
 * Khoản phải thu đã chốt không đổi theo, đúng nguyên tắc của phần thu phí.
 */
@Service
@RequiredArgsConstructor
public class TachNhapHoService {

    static final String CHU_HO = "Chủ hộ";
    private static final String KHAI_TU = "KHAI_TU";
    private static final int TUOI_LAP_HO = 18;

    private final HoKhauRepository hoKhauRepo;
    private final NhanKhauRepository nhanKhauRepo;
    private final ThuPhiHoKhauRepository thuPhiRepo;
    private final TaiKhoanRepository taiKhoanRepo;
    private final HoKhauService hoKhauService;
    private final BienDongService bienDongService;

    /** @return hộ mới */
    @Transactional
    public HoKhauResponseDto tach(Long hoId, TachHoRequestDto dto) {
        HoKhau hoCu = khoa(hoId);
        String soMoi = dto.soHoKhau().strip();
        if (hoKhauRepo.existsBySoHoKhauAndNgayXoaIsNull(soMoi)) {
            throw new BusinessException("Số hộ khẩu " + soMoi + " đã tồn tại");
        }
        Map<Long, NhanKhau> trongHo = thanhVien(hoId);
        Map<NhanKhau, String> chuyen = doiChieu(dto.thanhVien(), trongHo, hoCu);

        List<NhanKhau> chuHoMoi = chuyen.entrySet().stream()
                .filter(e -> e.getValue().equals(CHU_HO)).map(Map.Entry::getKey).toList();
        if (chuHoMoi.size() != 1) {
            throw new BadRequestException("Hộ mới phải có đúng một chủ hộ");
        }
        NhanKhau chuHo = chuHoMoi.get(0);
        for (NhanKhau nk : chuyen.keySet()) {
            if (KHAI_TU.equals(nk.getTrangThai())) {
                throw new BusinessException(nk.getHoTen() + " đã khai tử nên không tách được");
            }
            if (CHU_HO.equals(nk.getQuanHeChuHo())) {
                throw new BusinessException(nk.getHoTen() + " đang là chủ hộ, cần đổi chủ hộ trước khi tách");
            }
        }
        if (chuHo.getNgaySinh() == null || chuHo.getNgaySinh().plusYears(TUOI_LAP_HO).isAfter(LocalDate.now())) {
            throw new BusinessException("Chủ hộ mới phải đủ " + TUOI_LAP_HO + " tuổi");
        }
        if (trongHo.values().stream().allMatch(nk -> chuyen.containsKey(nk) || KHAI_TU.equals(nk.getTrangThai()))) {
            throw new BusinessException("Hộ " + hoCu.getSoHoKhau() + " phải còn ít nhất một người ở lại");
        }

        HoKhau hoMoi = hoKhauRepo.save(HoKhau.builder()
                .soHoKhau(soMoi)
                .tenChuHo(chuHo.getHoTen())
                .diaChi(dto.diaChi().strip())
                .ngayTao(LocalDate.now())
                .build());
        bienDongService.log(BienDongType.TACH_HO,
                "Lập hộ " + soMoi + ", tách từ hộ " + hoCu.getSoHoKhau(), hoMoi.getId(), null);
        chuyen(chuyen, hoMoi, nk -> bienDongService.log(BienDongType.TACH_HO,
                nk.getHoTen() + " tách sang hộ " + soMoi, hoId, nk.getId()));
        return hoKhauService.getById(hoMoi.getId());
    }

    /** Chuyển mọi người sang hộ đích rồi đóng hộ này. Người đã khai tử cũng chuyển theo để không mất hồ sơ. */
    @Transactional
    public HoKhauResponseDto nhap(Long hoId, NhapHoRequestDto dto) {
        Long dichId = dto.hoDichId();
        if (hoId.equals(dichId)) {
            throw new BadRequestException("Hộ nhận phải khác hộ đang nhập");
        }
        // Luôn khoá theo thứ tự id để hai lần nhập ngược chiều không chờ nhau mãi
        HoKhau truoc = khoa(Math.min(hoId, dichId));
        HoKhau sau = khoa(Math.max(hoId, dichId));
        HoKhau hoCu = hoId < dichId ? truoc : sau;
        HoKhau hoDich = hoId < dichId ? sau : truoc;

        if (thuPhiRepo.existsByHoKhauIdAndTrangThai(hoId, TrangThaiThuPhi.CHUA_NOP)) {
            throw new BusinessException("Hộ " + hoCu.getSoHoKhau()
                    + " còn khoản chưa nộp, cần thu hoặc xóa khoản đó trước khi nhập hộ");
        }
        Map<Long, NhanKhau> trongHo = thanhVien(hoId);
        Map<NhanKhau, String> chuyen = doiChieu(dto.thanhVien(), trongHo, hoCu);
        if (chuyen.size() != trongHo.size()) {
            throw new BadRequestException("Cần chọn quan hệ cho mọi người trong hộ " + hoCu.getSoHoKhau());
        }
        if (chuyen.containsValue(CHU_HO)) {
            throw new BadRequestException("Người nhập vào không thể là chủ hộ của hộ " + hoDich.getSoHoKhau());
        }

        chuyen(chuyen, hoDich, nk -> bienDongService.log(BienDongType.NHAP_HO,
                nk.getHoTen() + " nhập vào từ hộ " + hoCu.getSoHoKhau(), dichId, nk.getId()));
        hoCu.setNgayXoa(LocalDateTime.now());
        taiKhoanRepo.deleteByHoKhauId(hoId);
        bienDongService.log(BienDongType.NHAP_HO,
                "Đóng hộ " + hoCu.getSoHoKhau() + ", nhập vào hộ " + hoDich.getSoHoKhau(), hoId, null);
        return hoKhauService.getById(dichId);
    }

    private HoKhau khoa(Long id) {
        return hoKhauRepo.khoaTheoId(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ khẩu id = " + id));
    }

    private Map<Long, NhanKhau> thanhVien(Long hoId) {
        return nhanKhauRepo.findByHoKhauIdAndNgayXoaIsNullOrderByIdAsc(hoId).stream()
                .collect(Collectors.toMap(NhanKhau::getId, Function.identity()));
    }

    private static Map<NhanKhau, String> doiChieu(List<ThanhVienChuyenHoDto> ds, Map<Long, NhanKhau> trongHo, HoKhau ho) {
        Map<NhanKhau, String> kq = new LinkedHashMap<>();
        for (ThanhVienChuyenHoDto tv : ds) {
            NhanKhau nk = trongHo.get(tv.nhanKhauId());
            if (nk == null) {
                throw new BadRequestException("Nhân khẩu id = " + tv.nhanKhauId() + " không thuộc hộ " + ho.getSoHoKhau());
            }
            if (kq.put(nk, tv.quanHeChuHo().strip()) != null) {
                throw new BadRequestException(nk.getHoTen() + " bị chọn hai lần");
            }
        }
        return kq;
    }

    private static void chuyen(Map<NhanKhau, String> ds, HoKhau ho, Consumer<NhanKhau> ghiNhatKy) {
        ds.forEach((nk, quanHe) -> {
            nk.setHoKhauId(ho.getId());
            nk.setQuanHeChuHo(quanHe);
            ghiNhatKy.accept(nk);
        });
    }
}
