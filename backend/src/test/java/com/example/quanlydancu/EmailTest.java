package com.example.quanlydancu;

import com.example.quanlydancu.thongbao.EmailService;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = {"app.email.host=smtp.test", "app.email.from=khong-tra-loi@example.com",
        "app.email.web-url=https://web.test"})
class EmailTest extends IntegrationTest {

    /** 9 giờ sáng hôm nay: trong khung giờ được nhắc hạn. */
    private static final LocalDateTime SANG = LocalDate.now().atTime(9, 0);

    @MockitoBean JavaMailSender mail;
    @Autowired EmailService service;

    private final List<MimeMessage> daGui = new ArrayList<>();
    private long ho;
    private long dot;
    private String token;

    @BeforeEach
    void taoHoCoTaiKhoan() throws Exception {
        when(mail.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
        doAnswer(i -> daGui.add(i.getArgument(0))).when(mail).send(any(MimeMessage.class));
        ho = taoHo("HK1");
        taoNguoi(ho);
        token = tokenCuDan(ho, "HK1");
        dot = taoDotBatBuoc();
        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(status().isOk());
        hanNop(LocalDate.now().plusDays(3));
    }

    private void hanNop(LocalDate ngay) {
        jdbc.update("UPDATE dot_thu_phi SET ngay_bat_dau = ?, ngay_ket_thuc = ?", ngay.minusDays(20), ngay);
    }

    private void dangKy(String email) throws Exception {
        goiToken(token, HttpMethod.PUT, "/api/cu-dan/email", Map.of("email", email)).andExpect(status().isNoContent());
    }

    private void chay(LocalDateTime luc) {
        service.xepHang(luc);
        service.dangCho(luc).forEach(id -> service.gui(id, luc));
    }

    private String trangThaiThu() {
        return jdbc.queryForObject("SELECT trang_thai FROM thu_dien_tu", String.class);
    }

    @Test
    void cuDanTuDangKyVaHuyEmail() throws Exception {
        goiToken(token, HttpMethod.GET, "/api/cu-dan/ho", null)
                .andExpect(jsonPath("$.email").isEmpty()).andExpect(jsonPath("$.coGuiEmail").value(true));
        dangKy("nha.toi@example.com");
        goiToken(token, HttpMethod.GET, "/api/cu-dan/ho", null).andExpect(jsonPath("$.email").value("nha.toi@example.com"));
        for (String sai : new String[]{"khong-phai-email", "a@b", "a@example.com\r\nBcc: x@example.com", "a@example.com,b@example.com x"}) {
            goiToken(token, HttpMethod.PUT, "/api/cu-dan/email", Map.of("email", sai)).andExpect(status().isBadRequest());
        }
        goiToken(token, HttpMethod.PUT, "/api/cu-dan/email", Map.of()).andExpect(status().isBadRequest());

        goi("ADMIN", HttpMethod.PUT, "/api/cu-dan/email", Map.of("email", "")).andExpect(status().isForbidden());

        dangKy("");
        chay(SANG);
        assertThat(daGui).isEmpty();
    }

    @Test
    void nhacHanDungMotLanChoHoCoEmail() throws Exception {
        long khongEmail = taoHo("HK2");
        taoNguoi(khongEmail);
        post("/api/dot-thu-phi/" + dot + "/phat-hanh", null).andExpect(status().isOk());
        dangKy("nha.toi@example.com");

        hanNop(LocalDate.now().plusDays(4));
        chay(SANG);
        assertThat(daGui).as("còn hơn 3 ngày").isEmpty();

        hanNop(LocalDate.now().plusDays(3));
        chay(SANG.withHour(6));
        assertThat(daGui).as("ngoài giờ").isEmpty();

        chay(SANG);
        chay(SANG.plusHours(1));
        assertThat(daGui).hasSize(1);
        MimeMessage thu = daGui.get(0);
        assertThat(thu.getAllRecipients()).extracting(Object::toString).containsExactly("nha.toi@example.com");
        assertThat(thu.getSubject()).isEqualTo("Sắp tới hạn nộp: Đợt BAT_BUOC");
        assertThat(thu.getContent().toString()).contains("Hộ HK1", "6.000 đồng", "https://web.test/cu-dan")
                .doesNotContain("Chủ HK1", "Hà Nội");
    }

    @Test
    void nopTienThiNhanBienLaiVaKhongBiNhacNua() throws Exception {
        dangKy("nha.toi@example.com");
        jdbc.update("UPDATE dot_thu_phi SET ngay_ket_thuc = ?", LocalDate.now().plusDays(3));
        thu(ho, dot).andExpect(status().isCreated());

        chay(SANG);
        chay(SANG.plusMinutes(1));
        assertThat(daGui).hasSize(1);
        assertThat(daGui.get(0).getSubject()).isEqualTo("Đã nhận tiền: Đợt BAT_BUOC");
        ByteArrayOutputStream goc = new ByteArrayOutputStream();
        daGui.get(0).writeTo(goc);
        assertThat(goc.toString()).contains("application/pdf", "bien-lai-");
        assertThat(trangThaiThu()).isEqualTo("DA_GUI");
    }

    @Test
    void loiGuiThiThuLaiRoiMoiBo() throws Exception {
        dangKy("nha.toi@example.com");
        doThrow(new MailSendException("SMTP hỏng")).when(mail).send(any(MimeMessage.class));
        chay(SANG);
        assertThat(trangThaiThu()).isEqualTo("CHO");
        assertThat(service.dangCho(SANG.plusMinutes(4))).as("chưa tới giờ thử lại").isEmpty();
        assertThat(service.dangCho(SANG.plusMinutes(5))).hasSize(1);
        for (int i = 1; i <= 5; i++) {
            chay(SANG.plusHours(3L * i));
        }
        assertThat(trangThaiThu()).isEqualTo("LOI");
    }

    @Test
    void daNopTruocLucGuiThiBoQuaNhacHan() throws Exception {
        dangKy("nha.toi@example.com");
        service.xepHang(SANG);
        jdbc.update("UPDATE thu_phi_ho_khau SET trang_thai = 'DA_NOP'");
        service.dangCho(SANG).forEach(id -> service.gui(id, SANG));
        assertThat(daGui).isEmpty();
        assertThat(trangThaiThu()).isEqualTo("BO_QUA");
    }

    @Test
    void khongGuiBienLaiCuKhiMoiDangKy() throws Exception {
        thu(ho, dot).andExpect(status().isCreated());
        jdbc.update("UPDATE giao_dich_thanh_toan SET ngay_tao = ngay_tao - INTERVAL '5 days'");
        dangKy("nha.toi@example.com");
        chay(SANG);
        assertThat(daGui).isEmpty();
    }
}
