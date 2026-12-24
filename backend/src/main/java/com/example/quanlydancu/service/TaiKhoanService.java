package com.example.quanlydancu.service;

import com.example.quanlydancu.dto.response.TaiKhoanCuDanResponseDto;
import com.example.quanlydancu.dto.response.TaiKhoanResponseDto;
import com.example.quanlydancu.entity.HoKhau;
import com.example.quanlydancu.entity.TaiKhoan;
import com.example.quanlydancu.exception.BusinessException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.repository.HoKhauRepository;
import com.example.quanlydancu.repository.TaiKhoanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaiKhoanService {

    /** Bỏ các ký tự dễ đọc nhầm (0/O, 1/l/I) vì mật khẩu tạm thường được chép tay. */
    private static final String KY_TU_MAT_KHAU = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final int DO_DAI_MAT_KHAU_TAM = 10;

    private final TaiKhoanRepository repo;
    private final HoKhauRepository hoKhauRepo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final SecureRandom random = new SecureRandom();

    public List<TaiKhoanResponseDto> getAll() {
        return repo.findAll().stream()
                .map(this::toResponseDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        // Get the account to delete
        TaiKhoan account = repo.findById(id)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản id = " + id));

        // Get current user
        String currentUsername = auth.getName();
        TaiKhoan currentUser = repo.findByTenDangNhap(currentUsername)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản hiện tại"));

        // Cannot delete yourself
        if (account.getId().equals(currentUser.getId())) {
            throw new BusinessException("Không thể xóa chính tài khoản của bạn");
        }

        // Cannot delete admin accounts
        if ("ADMIN".equals(account.getVaiTro())) {
            throw new BusinessException("Không thể xóa tài khoản quản trị viên");
        }

        repo.deleteById(id);
    }

    /** Tạo tài khoản cư dân cho hộ; hộ đã có tài khoản thì cấp mật khẩu tạm mới. */
    @Transactional
    public TaiKhoanCuDanResponseDto capChoHo(Long hoKhauId) {
        HoKhau hk = hoKhauRepo.findByIdAndNgayXoaIsNull(hoKhauId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy hộ khẩu id = " + hoKhauId));

        TaiKhoan tk = repo.findByHoKhauId(hoKhauId).orElseGet(() -> taoTaiKhoanCuDan(hk));
        String matKhauTam = sinhMatKhauTam();
        tk.setMatKhau(encoder.encode(matKhauTam));
        tk.setPhaiDoiMatKhau(true);
        repo.save(tk);

        return TaiKhoanCuDanResponseDto.builder()
                .tenDangNhap(tk.getTenDangNhap())
                .matKhauTam(matKhauTam)
                .build();
    }

    private TaiKhoan taoTaiKhoanCuDan(HoKhau hk) {
        if (repo.findByTenDangNhap(hk.getSoHoKhau()).isPresent()) {
            throw new BusinessException("Tên đăng nhập " + hk.getSoHoKhau() + " đã được tài khoản khác sử dụng");
        }
        return TaiKhoan.builder()
                .tenDangNhap(hk.getSoHoKhau())
                .vaiTro("CU_DAN")
                .hoKhauId(hk.getId())
                .ngayTao(LocalDateTime.now())
                .build();
    }

    private String sinhMatKhauTam() {
        return random.ints(DO_DAI_MAT_KHAU_TAM, 0, KY_TU_MAT_KHAU.length())
                .mapToObj(i -> String.valueOf(KY_TU_MAT_KHAU.charAt(i)))
                .collect(Collectors.joining());
    }

    private TaiKhoanResponseDto toResponseDto(TaiKhoan entity) {
        return TaiKhoanResponseDto.builder()
                .id(entity.getId())
                .tenDangNhap(entity.getTenDangNhap())
                .vaiTro(entity.getVaiTro())
                .hoTen(entity.getHoTen())
                .email(entity.getEmail())
                .ngayTao(entity.getNgayTao())
                .build();
    }
}
