package com.example.quanlydancu.nhaplieu;

import com.example.quanlydancu.baocao.BangTinh;
import com.example.quanlydancu.baocao.BangTinh.Cot;
import com.example.quanlydancu.dto.request.HoKhauRequestDto;
import com.example.quanlydancu.dto.request.NhanKhauRequestDto;
import com.example.quanlydancu.entity.HoKhau;
import com.example.quanlydancu.exception.BadRequestException;
import com.example.quanlydancu.exception.BusinessException;
import com.example.quanlydancu.nhaplieu.KetQuaKiemTra.Ho;
import com.example.quanlydancu.nhaplieu.KetQuaKiemTra.Loi;
import com.example.quanlydancu.repository.HoKhauRepository;
import com.example.quanlydancu.repository.NhanKhauRepository;
import com.example.quanlydancu.service.HoKhauService;
import com.example.quanlydancu.service.NhanKhauService;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Nhập hộ khẩu và nhân khẩu từ Excel, cùng tên cột với file xuất ở báo cáo. Kiểm tra và ghi dùng chung
 * một lần đọc; ghi là một transaction, còn một lỗi thì không ghi gì. Hộ đã có trong hệ thống thì chỉ thêm
 * người, không sửa hộ. Người nhập vào luôn là thường trú.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NhapLieuService {

    static final int TOI_DA_NGUOI = 2000;
    private static final int TOI_DA_LOI = 200;
    private static final String SHEET_HO = "Hộ khẩu";
    private static final String SHEET_NGUOI = "Nhân khẩu";
    private static final String CHU_HO = "Chủ hộ";
    private static final String SO_HO = "Số hộ khẩu", DIA_CHI = "Địa chỉ", HO_TEN = "Họ tên",
            QUAN_HE = "Quan hệ với chủ hộ", NGAY_SINH = "Ngày sinh", GIOI_TINH = "Giới tính", DAN_TOC = "Dân tộc",
            QUOC_TICH = "Quốc tịch", QUE_QUAN = "Quê quán", NGHE = "Nghề nghiệp", CCCD = "CMND/CCCD",
            NGAY_CAP = "Ngày cấp", NOI_CAP = "Nơi cấp", GHI_CHU = "Ghi chú", TINH_TRANG = "Tình trạng";
    private static final List<String> COT_HO = List.of(SO_HO, DIA_CHI);
    private static final List<String> COT_NGUOI = List.of(SO_HO, HO_TEN, QUAN_HE, NGAY_SINH, GIOI_TINH, DAN_TOC,
            QUOC_TICH, QUE_QUAN, NGHE, CCCD, NGAY_CAP, NOI_CAP, GHI_CHU);
    /** Cột thiếu thì mọi dòng đều sai, nên báo một lỗi duy nhất ở dòng tên cột. */
    private static final List<String> COT_NGUOI_BAT_BUOC = List.of(SO_HO, HO_TEN, QUAN_HE, NGAY_SINH, GIOI_TINH,
            DAN_TOC, QUOC_TICH, QUE_QUAN, CCCD, NGAY_CAP, NOI_CAP);

    private static final String[] GIOI_TINH_HOP_LE = {"Nam", "Nữ", "Khác"};
    /** Cùng danh sách với QUAN_HE ở frontend/src/utils/labels.js. */
    private static final String[] QUAN_HE_HOP_LE = {CHU_HO, "Vợ/Chồng", "Con", "Bố/Mẹ", "Khác"};
    private static final Map<String, String> QUAN_HE_KHAC_TEN =
            Map.of("vợ", "Vợ/Chồng", "chồng", "Vợ/Chồng", "bố", "Bố/Mẹ", "mẹ", "Bố/Mẹ");

    /** Độ dài cột trong DB, và tên cột Excel ứng với từng trường của DTO. */
    private static final Map<String, Integer> DO_DAI = Map.of(SO_HO, 50, DIA_CHI, 255, HO_TEN, 255, DAN_TOC, 50,
            QUOC_TICH, 50, QUE_QUAN, 255, NGHE, 255, NOI_CAP, 255, GHI_CHU, 255);
    private static final Map<String, String> COT_CUA_TRUONG = Map.of("hoTen", HO_TEN, "ngaySinh", NGAY_SINH,
            "gioiTinh", GIOI_TINH, "danToc", DAN_TOC, "quocTich", QUOC_TICH, "queQuan", QUE_QUAN, "cmndCccd", CCCD);

    private final HoKhauRepository hoKhauRepo;
    private final NhanKhauRepository nhanKhauRepo;
    private final HoKhauService hoKhauService;
    private final NhanKhauService nhanKhauService;
    private final Validator validator;

    private static final class HoNhap {
        final String so;
        final String diaChi;
        final int dong;
        final HoKhau daCo;
        final List<NguoiNhap> nguoi = new ArrayList<>();

        HoNhap(String so, String diaChi, int dong, HoKhau daCo) {
            this.so = so;
            this.diaChi = diaChi;
            this.dong = dong;
            this.daCo = daCo;
        }

        String tenChuHo() {
            return daCo != null ? daCo.getTenChuHo() : nguoi.stream().filter(n -> CHU_HO.equals(n.dto.getQuanHeChuHo()))
                    .map(n -> n.dto.getHoTen()).findFirst().orElse(null);
        }
    }

    private record NguoiNhap(int dong, NhanKhauRequestDto dto) {}

    private record DuLieu(Collection<HoNhap> ho, List<Loi> loi) {
        void them(String sheet, int dong, String cot, String noiDung) {
            loi.add(new Loi(sheet, dong, cot, noiDung));
        }
    }

    // ---- File mẫu ----

    public byte[] fileMau() {
        List<String[]> huongDan = List.of(
                new String[]{"Hộ khẩu", "Mỗi hộ mới một dòng. Hộ đã có trong hệ thống thì không ghi lại ở sheet này."},
                new String[]{"Nhân khẩu", "Mỗi người một dòng, cột Số hộ khẩu trỏ tới hộ mới hoặc hộ đã có trong hệ thống."},
                new String[]{CHU_HO, "Mỗi hộ mới phải có đúng một người có quan hệ là Chủ hộ."},
                new String[]{QUAN_HE, "Một trong: " + String.join(", ", QUAN_HE_HOP_LE) + "."},
                new String[]{"Ngày", "Ghi theo ngày/tháng/năm, ví dụ 15/05/1990."},
                new String[]{CCCD, "Từ 14 tuổi phải có đủ số (12 chữ số), ngày cấp, nơi cấp. Dưới 14 tuổi để trống cả ba."},
                new String[]{"Tạm trú, tạm vắng", "Mọi người nhập vào đều là thường trú. Đăng ký tạm trú, tạm vắng sau khi nhập."},
                new String[]{"Giới hạn", "Tối đa " + TOI_DA_NGUOI + " người mỗi file. File có một lỗi thì không dòng nào được nhập."});
        try (BangTinh file = new BangTinh()) {
            return file.sheet(SHEET_HO, cotTrong(COT_HO), List.of()).nhanChu(SHEET_HO)
                    .sheet(SHEET_NGUOI, cotTrong(COT_NGUOI), List.of()).nhanChu(SHEET_NGUOI)
                    .luaChon(SHEET_NGUOI, COT_NGUOI.indexOf(QUAN_HE), TOI_DA_NGUOI, QUAN_HE_HOP_LE)
                    .luaChon(SHEET_NGUOI, COT_NGUOI.indexOf(GIOI_TINH), TOI_DA_NGUOI, GIOI_TINH_HOP_LE)
                    .sheet("Hướng dẫn", List.<Cot<String[]>>of(
                            new Cot<>("Mục", 22, d -> d[0]), new Cot<>("Cách ghi", 100, d -> d[1])), huongDan)
                    .xong();
        }
    }

    private static List<Cot<Object>> cotTrong(List<String> ten) {
        return ten.stream().map(t -> new Cot<>(t, DIA_CHI.equals(t) ? 44 : 20, d -> null)).toList();
    }

    // ---- Kiểm tra và ghi ----

    @Transactional(readOnly = true)
    public KetQuaKiemTra kiemTra(byte[] file) {
        return tomTat(doc(file));
    }

    private static KetQuaKiemTra tomTat(DuLieu d) {
        List<Ho> ho = d.ho.stream()
                .map(h -> new Ho(h.so, h.tenChuHo(), h.daCo != null ? h.daCo.getDiaChi() : h.diaChi,
                        h.nguoi.size(), h.daCo != null)).toList();
        return new KetQuaKiemTra((int) ho.stream().filter(h -> !h.daCo()).count(),
                ho.stream().mapToInt(Ho::soNguoi).sum(), ho, d.loi.stream().limit(TOI_DA_LOI).toList());
    }

    /** Đọc và kiểm tra lại từ đầu, vì dữ liệu trong hệ thống có thể đã đổi sau lần xem trước. */
    @Transactional
    public KetQuaKiemTra nhap(byte[] file, Authentication auth) {
        DuLieu d = doc(file);
        if (!d.loi.isEmpty()) {
            throw new BusinessException("File còn lỗi nên chưa nhập dòng nào. Vui lòng kiểm tra lại file");
        }
        for (HoNhap h : d.ho) {
            Long hoId = h.daCo != null ? h.daCo.getId() : hoKhauService.create(HoKhauRequestDto.builder()
                    .soHoKhau(h.so).tenChuHo(h.tenChuHo()).diaChi(h.diaChi).build(), auth).getId();
            for (NguoiNhap n : h.nguoi) {
                n.dto.setHoKhauId(hoId);
                nhanKhauService.create(n.dto, auth);
            }
        }
        KetQuaKiemTra kq = tomTat(d);
        log.info("{} nhập Excel {} hộ mới, {} nhân khẩu", auth.getName(), kq.soHoMoi(), kq.soNguoi());
        return kq;
    }

    private DuLieu doc(byte[] file) {
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            Sheet sheetNguoi = wb.getSheet(SHEET_NGUOI);
            if (sheetNguoi == null) {
                throw new BadRequestException("File không có sheet '" + SHEET_NGUOI + "'. Vui lòng dùng file mẫu");
            }
            Sheet sheetHo = wb.getSheet(SHEET_HO);
            return kiemTra(sheetHo == null ? null : new DocBang(sheetHo), new DocBang(sheetNguoi));
        } catch (BadRequestException e) {
            throw e;
        } catch (IOException | RuntimeException e) { // POI ném nhiều loại RuntimeException với file hỏng
            log.warn("Không đọc được file nhập liệu: {}", e.getClass().getName());
            throw new BadRequestException("Không đọc được file. Vui lòng dùng file Excel .xlsx theo mẫu");
        }
    }

    private DuLieu kiemTra(DocBang bangHo, DocBang bangNguoi) {
        if (bangNguoi.dong().size() > TOI_DA_NGUOI || bangHo != null && bangHo.dong().size() > TOI_DA_NGUOI) {
            throw new BadRequestException("Mỗi file chỉ nhập tối đa " + TOI_DA_NGUOI + " dòng, vui lòng chia nhỏ");
        }
        Map<String, HoNhap> ho = new LinkedHashMap<>();
        DuLieu d = new DuLieu(ho.values(), new ArrayList<>());
        boolean duCot = duCot(d, bangNguoi, SHEET_NGUOI, COT_NGUOI_BAT_BUOC);
        if (bangHo != null && !bangHo.dong().isEmpty()) {
            duCot &= duCot(d, bangHo, SHEET_HO, COT_HO);
        }
        if (!duCot) {
            return d;
        }
        Map<String, HoKhau> daCo = hoKhauRepo.findByNgayXoaIsNullOrderByIdAsc().stream()
                .filter(h -> h.getSoHoKhau() != null)
                .collect(Collectors.toMap(HoKhau::getSoHoKhau, Function.identity(), (a, b) -> a));

        if (bangHo != null) {
            for (DocBang.Dong r : bangHo.dong()) {
                docHo(d, r, ho, daCo);
            }
        }
        Set<String> cccdDaCo = cccdDaCo(bangNguoi);
        Map<String, Integer> cccdTrongFile = new HashMap<>();
        for (DocBang.Dong r : bangNguoi.dong()) {
            NhanKhauRequestDto dto = docNguoi(d, r);
            String so = dto.getCmndCccd();
            if (so != null) {
                Integer truoc = cccdTrongFile.putIfAbsent(so, r.so());
                if (truoc != null) {
                    d.them(SHEET_NGUOI, r.so(), CCCD, "Trùng với dòng " + truoc);
                } else if (cccdDaCo.contains(so)) {
                    d.them(SHEET_NGUOI, r.so(), CCCD, "Đã thuộc về một người khác trong hệ thống");
                }
            }
            xepVaoHo(d, r, dto, ho, daCo);
        }
        for (HoNhap h : ho.values()) {
            long chuHo = h.nguoi.stream().filter(n -> CHU_HO.equals(n.dto.getQuanHeChuHo())).count();
            if (h.daCo == null && chuHo != 1) {
                d.them(SHEET_HO, h.dong, null, chuHo == 0
                        ? "Hộ " + h.so + " chưa có ai là Chủ hộ trong sheet " + SHEET_NGUOI
                        : "Hộ " + h.so + " có " + chuHo + " người là Chủ hộ");
            }
        }
        if (ho.isEmpty() && d.loi.isEmpty()) {
            throw new BadRequestException("File chưa có dòng dữ liệu nào");
        }
        return d;
    }

    private static boolean duCot(DuLieu d, DocBang bang, String sheet, List<String> batBuoc) {
        List<String> thieu = batBuoc.stream().filter(c -> !bang.coCot(c)).toList();
        thieu.forEach(c -> d.them(sheet, 1, c, "Thiếu cột này"));
        return thieu.isEmpty();
    }

    private void docHo(DuLieu d, DocBang.Dong r, Map<String, HoNhap> ho, Map<String, HoKhau> daCo) {
        String so = chu(d, SHEET_HO, r, SO_HO);
        String diaChi = chu(d, SHEET_HO, r, DIA_CHI);
        if (diaChi == null) {
            d.them(SHEET_HO, r.so(), DIA_CHI, "Không được để trống");
        }
        if (so == null) {
            d.them(SHEET_HO, r.so(), SO_HO, "Không được để trống");
        } else if (daCo.containsKey(so)) {
            d.them(SHEET_HO, r.so(), SO_HO, "Hộ " + so + " đã có trong hệ thống. Muốn thêm người thì xoá dòng này");
        } else if (ho.containsKey(so)) {
            d.them(SHEET_HO, r.so(), SO_HO, "Trùng với dòng " + ho.get(so).dong);
        } else {
            ho.put(so, new HoNhap(so, diaChi, r.so(), null));
        }
    }

    private NhanKhauRequestDto docNguoi(DuLieu d, DocBang.Dong r) {
        int loiTruoc = d.loi.size();
        String quanHe = chu(d, SHEET_NGUOI, r, QUAN_HE);
        NhanKhauRequestDto dto = NhanKhauRequestDto.builder()
                .hoTen(chu(d, SHEET_NGUOI, r, HO_TEN))
                .quanHeChuHo(quanHe == null ? null : chon(d, r, QUAN_HE,
                        QUAN_HE_KHAC_TEN.getOrDefault(quanHe.toLowerCase(Locale.ROOT), quanHe), QUAN_HE_HOP_LE))
                .ngaySinh(ngay(d, r, NGAY_SINH))
                .gioiTinh(chon(d, r, GIOI_TINH, r.chu(GIOI_TINH), GIOI_TINH_HOP_LE))
                .danToc(chu(d, SHEET_NGUOI, r, DAN_TOC))
                .quocTich(chu(d, SHEET_NGUOI, r, QUOC_TICH))
                .queQuan(chu(d, SHEET_NGUOI, r, QUE_QUAN))
                .ngheNghiep(chu(d, SHEET_NGUOI, r, NGHE))
                .cmndCccd(r.cccd(CCCD))
                .ngayCap(ngay(d, r, NGAY_CAP))
                .noiCap(chu(d, SHEET_NGUOI, r, NOI_CAP))
                .ghiChu(chu(d, SHEET_NGUOI, r, GHI_CHU))
                .build();
        if (quanHe == null) {
            d.them(SHEET_NGUOI, r.so(), QUAN_HE, "Không được để trống");
        }
        String tinhTrang = r.chu(TINH_TRANG); // chỉ có ở file xuất từ báo cáo
        if (tinhTrang != null && !tinhTrang.equalsIgnoreCase("Thường trú")) {
            d.them(SHEET_NGUOI, r.so(), TINH_TRANG,
                    "Chỉ nhập được người thường trú. Tạm trú, tạm vắng đăng ký sau khi nhập");
        }
        if (d.loi.size() > loiTruoc) {
            return dto; // ô đã báo sai đang là null, kiểm tra tiếp sẽ báo lặp
        }
        validator.validate(dto).stream()
                .filter(v -> COT_CUA_TRUONG.containsKey(v.getPropertyPath().toString()))
                .forEach(v -> d.them(SHEET_NGUOI, r.so(), COT_CUA_TRUONG.get(v.getPropertyPath().toString()), v.getMessage()));
        if (d.loi.size() == loiTruoc) {
            try {
                NhanKhauService.validateCccdByAge(dto.getNgaySinh(), dto.getCmndCccd(), dto.getNgayCap(), dto.getNoiCap());
            } catch (BadRequestException e) {
                d.them(SHEET_NGUOI, r.so(), CCCD, e.getMessage());
            }
        }
        return dto;
    }

    private void xepVaoHo(DuLieu d, DocBang.Dong r, NhanKhauRequestDto dto, Map<String, HoNhap> ho, Map<String, HoKhau> daCo) {
        String so = r.chu(SO_HO);
        if (so == null) {
            d.them(SHEET_NGUOI, r.so(), SO_HO, "Không được để trống");
            return;
        }
        HoNhap h = ho.get(so);
        if (h == null && daCo.containsKey(so)) {
            h = new HoNhap(so, null, r.so(), daCo.get(so));
            ho.put(so, h);
        }
        if (h == null) {
            d.them(SHEET_NGUOI, r.so(), SO_HO, "Hộ " + so + " không có trong sheet " + SHEET_HO + " và cũng chưa có trong hệ thống");
            return;
        }
        if (h.daCo != null && CHU_HO.equals(dto.getQuanHeChuHo())) {
            d.them(SHEET_NGUOI, r.so(), QUAN_HE, "Hộ " + so + " đã có trong hệ thống nên không nhập thêm chủ hộ");
        }
        h.nguoi.add(new NguoiNhap(r.so(), dto));
    }

    private Set<String> cccdDaCo(DocBang bang) {
        List<String> so = bang.dong().stream().map(r -> r.cccd(CCCD)).filter(s -> s != null).toList();
        return so.isEmpty() ? Set.of() : nhanKhauRepo.cccdDaCo(so);
    }

    private static String chu(DuLieu d, String sheet, DocBang.Dong r, String cot) {
        String chu = r.chu(cot);
        if (chu != null && chu.length() > DO_DAI.getOrDefault(cot, Integer.MAX_VALUE)) {
            d.them(sheet, r.so(), cot, "Dài quá " + DO_DAI.get(cot) + " ký tự");
        }
        return chu;
    }

    private static LocalDate ngay(DuLieu d, DocBang.Dong r, String cot) {
        try {
            return r.ngay(cot);
        } catch (IllegalArgumentException e) {
            d.them(SHEET_NGUOI, r.so(), cot, "Không phải ngày hợp lệ. Ghi theo ngày/tháng/năm, ví dụ 15/05/1990");
            return null;
        }
    }

    private static String chon(DuLieu d, DocBang.Dong r, String cot, String giaTri, String[] hopLe) {
        for (String h : hopLe) {
            if (giaTri == null || h.equalsIgnoreCase(giaTri)) {
                return giaTri == null ? null : h;
            }
        }
        d.them(SHEET_NGUOI, r.so(), cot, "Chỉ nhận: " + String.join(", ", hopLe));
        return null;
    }
}
