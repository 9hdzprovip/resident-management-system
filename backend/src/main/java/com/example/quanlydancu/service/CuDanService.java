package com.example.quanlydancu.service;

import com.example.quanlydancu.baocao.BienLaiService;
import com.example.quanlydancu.dto.response.CuDanGiaoDichDto;
import com.example.quanlydancu.dto.response.CuDanHoDto;
import com.example.quanlydancu.dto.response.CuDanKhoanThuDto;
import com.example.quanlydancu.entity.HoKhau;
import com.example.quanlydancu.entity.TaiKhoan;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.LoaiThuPhi;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.payment.ThanhToanOnlineService;
import com.example.quanlydancu.repository.GiaoDichThanhToanRepository;
import com.example.quanlydancu.repository.HoKhauRepository;
import com.example.quanlydancu.repository.TaiKhoanRepository;
import com.example.quanlydancu.repository.ThuPhiHoKhauRepository;
import com.example.quanlydancu.thongbao.EmailProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dữ liệu cho cổng cư dân. Mọi hàm đều lấy hộ từ {@link #hoCuaToi}, không nhận hoKhauId từ client.
 * Khoản và giao dịch của hộ khác trả 404 để không lộ là mã đó có tồn tại.
 */
@Service
@RequiredArgsConstructor
public class CuDanService {

    private final TaiKhoanRepository taiKhoanRepo;
    private final HoKhauRepository hoKhauRepo;
    private final ThuPhiHoKhauRepository thuPhiRepo;
    private final GiaoDichThanhToanRepository giaoDichRepo;
    private final ThanhToanOnlineService thanhToan;
    private final BienLaiService bienLai;
    private final EmailProperties email;

    public CuDanHoDto ho(Authentication auth) {
        HoKhau ho = hoCuaToi(auth);
        return new CuDanHoDto(ho.getSoHoKhau(), ho.getTenChuHo(), ho.getDiaChi(), taiKhoanCua(ho).getEmail(), email.bat());
    }

    /** @param diaChi chuỗi rỗng là thôi nhận thông báo */
    @Transactional
    public void doiEmail(String diaChi, Authentication auth) {
        taiKhoanCua(hoCuaToi(auth)).setEmail(diaChi.isEmpty() ? null : diaChi);
    }

    private TaiKhoan taiKhoanCua(HoKhau ho) {
        return taiKhoanRepo.findByHoKhauId(ho.getId()).orElseThrow();
    }

    public List<CuDanKhoanThuDto> khoanThu(Authentication auth) {
        Long hoId = hoCuaToi(auth).getId();
        Map<Long, String> dangCho = new HashMap<>(); // xếp theo id nên giữ lại giao dịch mới nhất
        giaoDichRepo.findByThuPhiHoKhauIdAndKenhNotAndTrangThaiOrderByIdAsc(hoId, KenhThanhToan.TIEN_MAT, TrangThaiGiaoDich.CHO)
                .forEach(g -> dangCho.put(g.getThuPhi().getId(), g.getMaGiaoDich()));
        return thuPhiRepo.khoanBatBuocCuaHo(hoId).stream()
                .map(t -> CuDanKhoanThuDto.tu(t, dangCho.get(t.getId()))).toList();
    }

    public ThanhToanOnlineService.KetQuaTao thanhToan(Long khoanId, boolean taoMoi, String ip, Authentication auth) {
        kiemTraKhoanCuaToi(khoanId, auth);
        return thanhToan.taoChoKhoan(khoanId, taoMoi, ip, auth.getName());
    }

    public byte[] bienLai(Long khoanId, Authentication auth) {
        kiemTraKhoanCuaToi(khoanId, auth);
        return bienLai.taoPdf(khoanId);
    }

    public CuDanGiaoDichDto kiemTra(String maGiaoDich, Authentication auth) {
        Long hoId = hoCuaToi(auth).getId();
        if (!giaoDichRepo.existsByKenhNotAndMaGiaoDichAndThuPhiHoKhauId(KenhThanhToan.TIEN_MAT, maGiaoDich, hoId)) {
            throw new NotFoundException("Không tìm thấy giao dịch " + maGiaoDich);
        }
        return CuDanGiaoDichDto.tu(thanhToan.kiemTra(maGiaoDich));
    }

    /** Chỉ kiểm tra tồn tại, không nạp entity, để bước khoá dòng phía sau đọc trạng thái mới nhất. */
    private void kiemTraKhoanCuaToi(Long khoanId, Authentication auth) {
        if (!thuPhiRepo.existsByIdAndHoKhauIdAndTrangThaiNotAndDotThuPhiLoai(
                khoanId, hoCuaToi(auth).getId(), TrangThaiThuPhi.DA_HUY, LoaiThuPhi.BAT_BUOC)) {
            throw new NotFoundException("Không tìm thấy khoản thu " + khoanId);
        }
    }

    /**
     * Đọc lại DB ở mỗi request, nên tài khoản hoặc hộ bị xoá là mất quyền ngay dù JWT còn hạn.
     * Tìm theo id tài khoản chứ không theo tên, vì số hộ khẩu đã xoá có thể được cấp lại cho hộ khác.
     */
    private HoKhau hoCuaToi(Authentication auth) {
        TaiKhoan tk = auth.getDetails() instanceof Long id ? taiKhoanRepo.findById(id).orElse(null) : null;
        HoKhau ho = tk == null || tk.getHoKhauId() == null ? null
                : hoKhauRepo.findByIdAndNgayXoaIsNull(tk.getHoKhauId()).orElse(null);
        if (ho == null) {
            throw new InsufficientAuthenticationException("Tài khoản không còn hiệu lực, vui lòng đăng nhập lại");
        }
        if (tk.isPhaiDoiMatKhau()) {
            throw new AccessDeniedException("Vui lòng đổi mật khẩu tạm trước khi tiếp tục");
        }
        return ho;
    }
}
