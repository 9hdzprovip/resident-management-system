package com.example.quanlydancu.baocao;

import com.example.quanlydancu.entity.DotThuPhi;
import com.example.quanlydancu.entity.GiaoDichThanhToan;
import com.example.quanlydancu.entity.HoKhau;
import com.example.quanlydancu.entity.ThuPhiHoKhau;
import com.example.quanlydancu.enums.KenhThanhToan;
import com.example.quanlydancu.enums.TrangThaiGiaoDich;
import com.example.quanlydancu.enums.TrangThaiThuPhi;
import com.example.quanlydancu.exception.BusinessException;
import com.example.quanlydancu.exception.NotFoundException;
import com.example.quanlydancu.repository.GiaoDichThanhToanRepository;
import com.example.quanlydancu.repository.ThuPhiHoKhauRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Biên lai PDF khổ A5 ngang cho khoản đã nộp. Cư dân cũng tải được, nên không in ghi chú nội bộ
 * hay tên đăng nhập của cán bộ. Đây không phải hoá đơn điện tử.
 */
@Service
@RequiredArgsConstructor
public class BienLaiService {

    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final BaseFont THUONG = font("Barlow-Regular.ttf");
    private static final BaseFont DAM = font("Barlow-SemiBold.ttf");

    private final ThuPhiHoKhauRepository thuPhiRepo;
    private final GiaoDichThanhToanRepository giaoDichRepo;

    @Transactional(readOnly = true)
    public byte[] taoPdf(Long khoanId) {
        ThuPhiHoKhau khoan = thuPhiRepo.findById(khoanId)
                .filter(t -> t.getTrangThai() != TrangThaiThuPhi.DA_HUY)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy khoản thu " + khoanId));
        if (!khoan.getTrangThai().daThu()) {
            throw new BusinessException("Khoản này chưa nộp nên chưa có biên lai");
        }
        List<GiaoDichThanhToan> lanNop = giaoDichRepo.findByThuPhiId(khoanId).stream()
                .filter(g -> g.getTrangThai() == TrangThaiGiaoDich.THANH_CONG)
                .sorted(Comparator.comparing(GiaoDichThanhToan::getNgayThanhToan)).toList();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A5.rotate(), 40, 40, 32, 28);
        PdfWriter.getInstance(pdf, out);
        pdf.addTitle("Biên lai " + soBienLai(khoan));
        pdf.open();
        viet(pdf, khoan, lanNop);
        pdf.close();
        return out.toByteArray();
    }

    static String soBienLai(ThuPhiHoKhau khoan) {
        return String.format("BL%06d", khoan.getId());
    }

    private void viet(Document pdf, ThuPhiHoKhau khoan, List<GiaoDichThanhToan> lanNop) {
        HoKhau ho = khoan.getHoKhau();
        DotThuPhi dot = khoan.getDotThuPhi();

        pdf.add(doan("BIÊN LAI THU PHÍ", DAM, 18, Element.ALIGN_CENTER, 0));
        pdf.add(doan("Số " + soBienLai(khoan), THUONG, 11, Element.ALIGN_CENTER, 12));

        PdfPTable tt = bang(new float[]{26, 74});
        dong(tt, "Hộ khẩu số", ho.getSoHoKhau());
        dong(tt, "Chủ hộ", ho.getTenChuHo());
        dong(tt, "Địa chỉ", ho.getDiaChi());
        dong(tt, "Nội dung thu", dot.getTenDot()
                + (dot.getNgayBatDau() == null || dot.getNgayKetThuc() == null ? ""
                : " (" + NGAY.format(dot.getNgayBatDau()) + " đến " + NGAY.format(dot.getNgayKetThuc()) + ")"));
        if (khoan.getSoNguoi() != null && khoan.getSoNguoi() > 0) {
            dong(tt, "Số người tính phí", khoan.getSoNguoi().toString());
        }
        dong(tt, "Số tiền", tien(khoan.getTongPhi()));
        dong(tt, "Bằng chữ", SoThanhChu.dong(khoan.getTongPhi().setScale(0, RoundingMode.HALF_UP).longValueExact()));
        pdf.add(tt);

        PdfPTable gd = bang(new float[]{22, 16, 40, 22});
        gd.setSpacingBefore(12);
        for (String ten : new String[]{"Ngày nộp", "Hình thức", "Mã giao dịch"}) {
            gd.addCell(o(ten, DAM, Element.ALIGN_LEFT, true));
        }
        gd.addCell(o("Đã nhận", DAM, Element.ALIGN_RIGHT, true));
        for (GiaoDichThanhToan g : lanNop) {
            boolean tienMat = g.getKenh() == KenhThanhToan.TIEN_MAT;
            gd.addCell(o((tienMat ? NGAY : NGAY_GIO).format(g.getNgayThanhToan()), THUONG, Element.ALIGN_LEFT, true));
            gd.addCell(o(BaoCaoService.tenKenh(g.getKenh()), THUONG, Element.ALIGN_LEFT, true));
            gd.addCell(o(tienMat ? "" : g.getMaGiaoDich(), THUONG, Element.ALIGN_LEFT, true));
            gd.addCell(o(tien(g.getSoTien()), THUONG, Element.ALIGN_RIGHT, true));
        }
        pdf.add(gd);
        if (khoan.getTrangThai() == TrangThaiThuPhi.NOP_THUA) {
            pdf.add(doan("Khoản này đã nhận tiền nhiều hơn số phải nộp, phần thừa sẽ được hoàn lại.",
                    THUONG, 10, Element.ALIGN_LEFT, 0));
        }

        if (lanNop.stream().anyMatch(g -> g.getKenh() == KenhThanhToan.TIEN_MAT)) {
            PdfPTable ky = bang(new float[]{50, 50});
            ky.setSpacingBefore(14);
            for (String ai : new String[]{"Người nộp tiền", "Người thu tiền"}) {
                PdfPCell o = o(ai, DAM, Element.ALIGN_CENTER, false);
                o.addElement(doan(ai, DAM, 11, Element.ALIGN_CENTER, 0));
                o.addElement(doan("(ký, ghi rõ họ tên)", THUONG, 10, Element.ALIGN_CENTER, 0));
                ky.addCell(o);
            }
            pdf.add(ky);
        } else {
            pdf.add(doan("Khoản này được thanh toán online. Biên lai lập ngày " + NGAY.format(LocalDate.now()) + ".",
                    THUONG, 10, Element.ALIGN_LEFT, 0));
        }
    }

    private static PdfPTable bang(float[] rong) {
        PdfPTable bang = new PdfPTable(rong);
        bang.setWidthPercentage(100);
        return bang;
    }

    private static void dong(PdfPTable bang, String nhan, String giaTri) {
        bang.addCell(o(nhan, THUONG, Element.ALIGN_LEFT, false));
        bang.addCell(o(giaTri, DAM, Element.ALIGN_LEFT, false));
    }

    private static PdfPCell o(String chu, BaseFont font, int canh, boolean vien) {
        PdfPCell o = new PdfPCell(new Phrase(chuanHoa(chu), new Font(font, 11)));
        o.setHorizontalAlignment(canh);
        o.setBorder(vien ? Rectangle.BOTTOM : Rectangle.NO_BORDER);
        o.setBorderWidth(0.5f);
        o.setPadding(3);
        o.setPaddingBottom(vien ? 6 : 3);
        return o;
    }

    private static Paragraph doan(String chu, BaseFont font, float co, int canh, float cachSau) {
        Paragraph p = new Paragraph(chuanHoa(chu), new Font(font, co));
        p.setAlignment(canh);
        p.setSpacingAfter(cachSau);
        return p;
    }

    /** Font chỉ có chữ dựng sẵn (ệ), không ghép được dấu rời (e + ̣ + ̂). */
    private static String chuanHoa(String chu) {
        return chu == null ? "" : Normalizer.normalize(chu, Normalizer.Form.NFC);
    }

    private static String tien(BigDecimal soTien) {
        return new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN")))
                .format(soTien) + " đồng";
    }

    private static BaseFont font(String ten) {
        try {
            byte[] ttf = new ClassPathResource("fonts/" + ten).getContentAsByteArray();
            return BaseFont.createFont(ten, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, ttf, null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
