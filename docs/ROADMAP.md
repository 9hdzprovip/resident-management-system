# Lộ trình nâng cấp

Hiện trạng: giai đoạn 0 đến 4B đã nằm trong nhánh `main`, trừ Zalo ZNS. Đã thử trả tiền với sandbox thật của SePay; VNPAY mới thử bằng trang giả lập trong ứng dụng.
Đích đến: hộ dân thanh toán online, hệ thống tự gạch nợ, kế toán chỉ xử lý ngoại lệ. Phần thanh toán dùng **sandbox của SePay** (hoặc VNPAY), không cần API ngân hàng thật.

| Giai đoạn | Nội dung | Vì sao ở vị trí này | Trạng thái |
|---|---|---|---|
| 0 | Vá bảo mật và lỗi tính phí | Đang sai tiền và ai cũng tự tạo được ADMIN | Xong |
| 1 | Nền tảng: migration, test, CI, nâng phiên bản | Cần có trước khi làm thanh toán | Xong |
| 2 | Khoản phải thu (công nợ) | Chưa có thứ để gắn mã thanh toán | Xong |
| 3 | Thanh toán online: sandbox SePay hoặc VNPAY, IPN, đối soát | Mục tiêu chính | Xong, đã thử sandbox thật của SePay |
| 4A | Cổng cư dân: người dân tự vào web nộp tiền | Dùng thẳng phần VNPAY của giai đoạn 3 | Xong, bỏ thử trên điện thoại thật |
| 4B | Thông báo, báo cáo, nhập liệu | Dùng dữ liệu từ giai đoạn 2 và 3 | Xong, trừ Zalo ZNS |
| 5 | Mở rộng | Khi có nhu cầu thật | Chưa làm |

Giai đoạn 0, 1, 2 là điều kiện bắt buộc của giai đoạn 3.

---

## Giai đoạn 0: Vá gấp

**Đã xong.** Bảng dưới mô tả lỗi trước khi sửa.

Cột "Kiểm chứng": **chạy thử** là đã tái hiện trên API đang chạy, **đọc code** là chưa chạy thử.

| # | Vấn đề | Cách sửa | Kiểm chứng |
|---|---|---|---|
| 0.1 | `POST /api/auth/register` mở công khai và nhận cả `role: ADMIN` | Bỏ endpoint này, chỉ giữ `POST /api/tai-khoan` (ADMIN). Tạo ADMIN đầu tiên từ biến môi trường khi khởi động | Chạy thử |
| 0.2 | Khoá JWT viết cứng trong `JwtUtil` và đã nằm trong lịch sử git | Đọc từ `JWT_SECRET`, **sinh khoá mới**, không khởi động nếu thiếu | Đọc code |
| 0.3 | Người đã khai tử vẫn bị tính phí | `NhanKhauRepository.countActiveMembers` loại `KHAI_TU`; `khaiTu()` gọi tính lại phí | Chạy thử |
| 0.4 | Đăng ký tạm vắng cho tương lai là được trừ phí ngay | `countActiveMembers` phải xét cả `tamVangTu` | Đọc code |
| 0.5 | Sửa nhân khẩu cho phép trùng CCCD | Kiểm tra trùng trong `update()`, thêm unique index | Chạy thử |
| 0.6 | Token thiếu hoặc hết hạn trả 403, frontend chỉ xử lý 401 nên không tự đăng xuất | Thêm `AuthenticationEntryPoint` trả 401 | Chạy thử |
| 0.7 | Xoá đợt thu phí xoá luôn mọi khoản đã thu (`cascade = ALL`) | Chặn xoá khi đã có khoản thu | Đọc code |
| 0.8 | Xoá hộ khẩu xoá luôn nhật ký biến động và lịch sử nộp tiền | Xoá mềm; bỏ `ON DELETE CASCADE` ở `bien_dong`, `thu_phi_ho_khau` | Đọc code |
| 0.9 | Tạm trú, tạm vắng, khai tử ghi hai bảng mà không có `@Transactional` | Thêm `@Transactional` | Đọc code |
| 0.10 | Thiếu tham số hoặc sai đường dẫn trả 500 kèm thông báo nội bộ | Bổ sung handler 400 và 404, không trả `ex.getMessage()` ở lỗi 500 | Chạy thử |

**Xong khi:** mỗi dòng có một test tái hiện lỗi và test đó đã xanh.

## Giai đoạn 1: Nền tảng

**Đã xong**, kể cả phân trang: Biến động chia trang ở máy chủ, các danh sách khác chia ở giao diện (20 dòng một trang). Các mục dưới mô tả hiện trạng trước khi làm. Chưa lên Spring Boot 4.x.

- **Migration:** dùng Flyway, lấy schema cũ làm bản đầu. Đặt `ddl-auto=validate`.
- **Ràng buộc DB:** unique `(ho_khau_id, dot_thu_phi_id)`. Hiện chỉ kiểm tra trong code nên hai request đồng thời có thể ghi trùng.
- **Test:** JUnit + Testcontainers cho công thức phí và phân quyền; Vitest cho phần validate CCCD.
- **CI:** GitHub Actions chạy test, lint, build. ESLint hiện báo 24 lỗi, chủ yếu do `return <NoPermission/>` đứng trước `useEffect`; đưa kiểm tra quyền lên router là hết phần lớn.
- **Phiên bản:** Spring Boot 3.3 đã hết hỗ trợ. Lên 3.5 trước, có test rồi mới lên 4.x. Nâng JJWT 0.11 cùng lúc.
- **Cấu hình:** DB, CORS và `VITE_API_BASE_URL` đọc từ môi trường. URL API đang viết cứng ở `apiClient.js` và `LoginPage.jsx`.
- **Docker Compose:** đưa vào repo (hiện bị `.gitignore`), gồm db, backend, frontend.
- **Nhật ký:** thêm `nguoi_thuc_hien` vào `bien_dong`. Hiện không biết ai đã sửa.
- **Hiệu năng:** `GET /api/ho-khau` chạy một truy vấn cho mỗi hộ; thêm phân trang và gộp truy vấn.

## Giai đoạn 2: Khoản phải thu

**Đã xong.** Dùng luôn bảng `thu_phi_ho_khau` làm khoản phải thu, không tạo bảng mới.

```text
dot_thu_phi 1──n thu_phi_ho_khau 1──n giao_dich_thanh_toan        vnpay_ipn (bản gốc VNPAY gửi về)
```

- Trạng thái khoản: `CHUA_NOP`, `DA_NOP`, `NOP_THUA`, `DA_HUY`. Không có nộp thiếu vì VNPAY luôn thu đủ số tiền.
- Nút "Phát hành đợt thu" tạo khoản cho mọi hộ có nhân khẩu và **chốt số tiền**. Nhân khẩu đổi sau đó không làm đổi khoản; muốn tính lại thì hủy khoản rồi phát hành lại.
- Thu tiền mặt cũng ghi vào `giao_dich_thanh_toan` để chỉ có một nguồn số liệu.
- Xoá khoản thu là chuyển sang `DA_HUY`, không mất dòng nào. Khoản đã trả online thì không hủy được.
- Chỉ đợt **bắt buộc** phát hành và trả online được.

## Giai đoạn 3: Thanh toán online qua VNPAY sandbox

**Đổi sang SePay (24/12/2026):** đã kích hoạt merchant VNPAY nhưng không nhận được thư chứa khoá, nên dùng Cổng thanh toán SePay, môi trường Sandbox. Đặt `KENH_ONLINE=SEPAY`; code VNPAY vẫn giữ để dùng lại khi có khoá. Đã có test tự động và đã thử với sandbox thật của SePay ngày 24/12/2026: tạo đơn, trả bằng VietQR giả lập, quay về trang kết quả, gạch nợ và huỷ đơn đều chạy. IPN `ORDER_PAID` tới sau khoảng 2 giây và tự gạch nợ, không cần trang kết quả.

**Đã có code và test tự động.** Phạm vi là đồ án nên chỉ chạy trên **sandbox**: không có tiền thật, không cần hợp đồng ngân hàng.

Chưa đăng ký sandbox thì đặt `VNPAY_GIA_LAP=true` trong `backend/.env`: ứng dụng tự đóng vai VNPAY, có trang chọn kết quả và gửi IPN có chữ ký. Ai mở được trang này đều tự xác nhận được thanh toán, nên không bật khi đưa lên mạng.

### Chuẩn bị

1. Đăng ký merchant test tại `https://sandbox.vnpayment.vn/devreg/` (tự chuyển sang `pay.vnpaytest.vn/dev-registration`), nhận `vnp_TmnCode` và `vnp_HashSecret` qua email. Form không hỏi giấy tờ doanh nghiệp, chỉ cần bốn ô, đều bắt buộc: tên website, địa chỉ website, email, IPN URL công khai.
2. Đặt vào biến môi trường, không commit:
   ```properties
   VNPAY_TMN_CODE=
   VNPAY_HASH_SECRET=
   VNPAY_PAY_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
   VNPAY_RETURN_URL=http://localhost:5173/thanh-toan/ket-qua
   ```
   Tên miền `vnpaytest.vn` là của VNPAY (trang đăng ký chính thức chuyển sang đó), nên URL thanh toán có thể khác mẫu trên. **Lấy URL đúng như trong email đăng ký.**
3. Mở tunnel HTTPS (ngrok hoặc cloudflared) vào cổng 8080 và khai báo URL IPN với VNPAY. Không có tunnel thì vẫn thử được bằng cách hỏi trạng thái qua `querydr`.

### Thẻ test

| Thẻ NCB | Kết quả |
|---|---|
| 9704198526191432198 | Thành công, OTP `123456` |
| 9704195798459170488 | Không đủ số dư |
| 9704192181368742 | Thẻ chưa kích hoạt |
| 9704193370791314 | Thẻ bị khoá |
| 9704194841945513 | Thẻ hết hạn |

Tên chủ thẻ `NGUYEN VAN A`, ngày phát hành `07/15`.

### Luồng xử lý

```text
Bấm "Thanh toán VNPAY" ở khoản chưa nộp
  → backend tạo giao dịch chờ và URL có chữ ký → trình duyệt chuyển sang VNPAY
  → nhập thẻ test
  ├─ ReturnURL: trình duyệt quay về, CHỈ hiển thị kết quả
  └─ IPN: VNPAY gọi thẳng backend, đây mới là nơi GẠCH NỢ
```

IPN phải kiểm tra theo thứ tự và trả JSON `{"RspCode","Message"}`:

| Bước | Nếu sai trả |
|---|---|
| Chữ ký HMAC-SHA512 | `97` |
| Có giao dịch theo `vnp_TxnRef` | `01` |
| Số tiền khớp | `04` |
| Chưa xử lý trước đó | `02` |
| Ghi nhận trong một transaction DB | `00`, lỗi khác `99` |

VNPAY dừng khi nhận `00` hoặc `02`; các mã khác bị gọi lại, tối đa 10 lần, cách nhau 5 phút. Giao dịch thất bại (`vnp_ResponseCode` khác `00`) vẫn trả `00` sau khi đã lưu trạng thái thất bại.

### Backend

```text
com.example.quanlydancu.payment
├── VnpayGateway             # tạo URL, kiểm tra chữ ký, querydr
├── ThanhToanOnlineService    # tạo giao dịch, xử lý kết quả
├── GhiNhanThanhToanService  # nơi duy nhất chuyển khoản sang đã nộp
├── ThanhToanController      # các endpoint bên dưới
├── DoiSoatJob               # 5 phút một lần, hỏi lại giao dịch còn chờ
└── GiaLapVnpayController    # chỉ có khi VNPAY_GIA_LAP=true
```

| Endpoint | Quyền |
|---|---|
| `POST /api/dot-thu-phi/{id}/phat-hanh` | ADMIN, KETOAN |
| `POST /api/thanh-toan/online` | ADMIN, KETOAN |
| `POST /api/thanh-toan/{maGiaoDich}/kiem-tra` | ADMIN, KETOAN |
| `GET /api/thanh-toan/vnpay/ipn` | Công khai, kiểm tra chữ ký |
| `GET /api/doi-soat?tuNgay=&denNgay=` | ADMIN, KETOAN |

### Chỗ dễ sai

- `vnp_Amount` là số tiền **nhân 100**. `dinhMuc` đang có 2 chữ số thập phân nên phải làm tròn về đồng lúc phát hành.
- `vnp_TxnRef` không được trùng trong ngày. Mỗi lần bấm thanh toán tạo một mã mới, không dùng thẳng id khoản thu.
- `vnp_CreateDate` và `vnp_ExpireDate` theo GMT+7. Chỉ định `Asia/Ho_Chi_Minh`, đừng dùng giờ máy chủ.
- Không gạch nợ ở ReturnURL, vì người dùng có thể đóng trình duyệt hoặc sửa URL.
- Hai giao dịch cùng thành công cho một khoản: ghi cả hai, chuyển `NOP_THUA`, kế toán xử lý.
- `vnp_OrderInfo` không chứa họ tên hay CCCD.

### Việc còn lại

1. Đăng ký sandbox, điền `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`, đặt `VNPAY_GIA_LAP=false`.
2. Thử cả 5 thẻ ở trên: thẻ thành công thì khoản chuyển "Đã nộp", bốn thẻ lỗi thì vẫn "Chưa nộp".
3. Mở tunnel để nhận IPN thật (`https://<tunnel>/api/thanh-toan/vnpay/ipn`), rồi tắt tunnel và kiểm tra `querydr` vẫn gạch nợ được.

### Tuỳ chọn: dùng thật sau này

| Kênh | Khi nào dùng | Lưu ý |
|---|---|---|
| VNPAY bản thật | Giữ nguyên code, đổi khoá và URL | Phải ký hợp đồng merchant |
| payOS | Muốn QR chuyển khoản theo từng khoản | Chữ ký HMAC-SHA256, có SDK Java `vn.payos:payos-java` |
| SePay | Muốn một QR cố định cho mỗi hộ | Khớp theo nội dung chuyển khoản, chống trùng theo `id` |
| API trực tiếp của ngân hàng | Quy mô lớn, có pháp nhân | Thông tư 64/2024/TT-NHNN yêu cầu hợp đồng với ngân hàng |

## Giai đoạn 4A: Cổng cư dân, người dân tự vào web nộp tiền

**Đã xong** cả năm bước. Đã trả thử (không phải tiền thật) trên sandbox của SePay bằng trình duyệt máy tính; giao diện đã xem ở khổ điện thoại. Không thử trên điện thoại thật (quyết định ngày 24/12/2026).

**Kết quả mong muốn:** cư dân mở web trên điện thoại, đăng nhập, thấy các khoản hộ mình phải nộp, bấm "Nộp tiền", trả qua VNPAY rồi thấy khoản chuyển thành "Đã nộp". Kế toán không phải làm gì.

Phần VNPAY, gạch nợ và đối soát ở giai đoạn 3 dùng lại nguyên vẹn. Việc mới là tài khoản cư dân, API chỉ trả dữ liệu của đúng một hộ, và giao diện riêng.

### Các lựa chọn mặc định

Đổi được, nhưng nên chốt trước khi viết code.

| Câu hỏi | Chọn | Lý do |
|---|---|---|
| Ai tạo tài khoản? | ADMIN tạo cho từng hộ, đưa mật khẩu tạm cho chủ hộ | Tự đăng ký thì không có cách chắc chắn để biết người đăng ký thuộc hộ đó |
| Mấy tài khoản một hộ? | Một, tên đăng nhập là số hộ khẩu | Đủ để nộp tiền, dễ nhớ |
| Có cho tra cứu không cần đăng nhập? | Không | Số hộ khẩu dễ đoán (HK001, HK002...), ai cũng xem được tên và khoản nợ của nhà khác |
| Cư dân thấy gì? | Số hộ, tên chủ hộ, địa chỉ, khoản phải nộp, lịch sử nộp | Chưa cần hiện CCCD hay danh sách nhân khẩu |
| Khoản nào hiện ra? | Chỉ khoản **đã phát hành** của đợt bắt buộc | Dòng tạm tính còn thay đổi, không nên cho trả |

### Bước 1: Tài khoản cư dân (backend)

**Đã xong.**

- Migration `V7__tai_khoan_cu_dan.sql`: thêm `ho_khau_id` (khoá ngoại tới `ho_khau`) và `phai_doi_mat_khau` vào `tai_khoan`; `CHECK` để `ho_khau_id` có giá trị khi và chỉ khi vai trò là `CU_DAN`; unique index trên `ho_khau_id`. Sửa entity `TaiKhoan` cho khớp vì `ddl-auto=validate`.
- `POST /api/ho-khau/{id}/tai-khoan` (ADMIN): tạo tài khoản `CU_DAN` với mật khẩu tạm ngẫu nhiên và trả mật khẩu về **đúng một lần**. Gọi lại khi đã có tài khoản thì cấp mật khẩu tạm mới.
- Giữ nguyên `RegisterRequestDto`: `POST /api/tai-khoan` vẫn chỉ nhận ba vai trò cán bộ, để không tạo được cư dân thiếu hộ.
- `POST /api/auth/doi-mat-khau`: cần mật khẩu cũ. `LoginResponseDto` trả thêm `phaiDoiMatKhau`. Khi cờ này còn bật, các API `/api/cu-dan/**` phải từ chối, không chỉ chặn ở frontend.
- Xoá hộ khẩu thì xoá luôn tài khoản cư dân của hộ. Số hộ khẩu đã xoá được phép dùng lại, nên giữ tài khoản cũ sẽ trùng tên đăng nhập, và chủ cũ vẫn đăng nhập được.

### Bước 2: API cư dân (backend)

**Đã xong.** Cả bảy test bắt buộc ở cuối mục này đều có trong `CuDanTest` và `PhanQuyenTest`.

| Endpoint | Việc |
|---|---|
| `GET /api/cu-dan/ho` | Số hộ, chủ hộ, địa chỉ |
| `GET /api/cu-dan/khoan-thu` | Khoản đã phát hành của hộ, bỏ `DA_HUY`, khoản chưa nộp lên trước |
| `POST /api/cu-dan/khoan-thu/{id}/thanh-toan` | Tạo giao dịch và URL VNPAY |
| `POST /api/cu-dan/giao-dich/{maGiaoDich}/kiem-tra` | Xem kết quả giao dịch |

Tất cả dùng `@PreAuthorize("hasAuthority('CU_DAN')")` và đặt trong một controller riêng.

**Quy tắc quan trọng nhất:** API cư dân không bao giờ nhận `hoKhauId` từ client. Backend tìm hộ từ tài khoản đang đăng nhập, đọc lại DB ở mỗi request. Nhờ vậy tài khoản bị xoá thì mất quyền ngay, dù JWT còn hạn tới 24 giờ.

**Số hộ khẩu dùng lại:** JWT chỉ ghi tên đăng nhập. Xoá HK001 rồi tạo hộ HK001 mới có tài khoản thì token của chủ cũ khớp với tài khoản mới. Token cư dân phải mang thêm id tài khoản và được đối chiếu ở mỗi request.

- Khoản hoặc giao dịch của hộ khác trả **404**, không trả 403, để không lộ là mã đó có tồn tại.
- Gọi `ThanhToanOnlineService.taoChoKhoan(...)` sau khi đã kiểm tra khoản thuộc hộ. Không đi đường `layHoacTaoKhoanBatBuoc` để tạo khoản mới từ phía cư dân.
- Dùng DTO riêng, không trả `nguoiThucHien` hay `ghiChu` của cán bộ.
- Các API hiện có đều liệt kê rõ vai trò trong `@PreAuthorize` nên `CU_DAN` tự động bị 403. Thêm test để giữ điều này khi có API mới.

### Bước 3: Trang kết quả dùng chung

**Đã xong.** Máy nào có `backend/.env` từ trước thì phải sửa tay `VNPAY_RETURN_URL` thành `/thanh-toan/ket-qua`.

Trước đó `VNPAY_RETURN_URL` trỏ về `/admin/thanh-toan/ket-qua`, trang chỉ cho ADMIN và KETOAN, nên cư dân trả tiền xong sẽ gặp "Không có quyền".

- Thêm route `/thanh-toan/ket-qua`, chuyển tiếp theo vai trò sang trang của cán bộ hoặc của cư dân và **giữ nguyên query string**. Hết phiên thì cho đăng nhập lại rồi quay về đúng chỗ.
- Tách phần hiển thị của `KetQuaThanhToanPage` thành component dùng chung, nhận hàm kiểm tra giao dịch và đường dẫn quay về.
- Đổi URL ở `application.properties`, `backend/.env.example`, `docker-compose.yml`, và `backend/.env` trên từng máy.

### Bước 4: Giao diện cư dân (frontend)

**Đã xong**, đã đi hết luồng trên trình duyệt ở khổ điện thoại bằng chế độ giả lập.

- Route `/cu-dan` bọc bằng `RequireRole roles={["CU_DAN"]}`, layout riêng không có menu trái, làm cho điện thoại trước.
- Trang chính: tên hộ, tổng còn phải nộp, danh sách khoản chưa nộp có nút "Nộp tiền", bên dưới là lịch sử đã nộp. Hộ không nợ thì nói rõ "Hộ mình đã nộp đủ".
- Trang đổi mật khẩu, bắt buộc ở lần đăng nhập đầu.
- Đăng nhập: bỏ ô chọn vai trò, chuyển trang theo `role` backend trả về. Cư dân không cần biết mình thuộc vai trò nào. Đường dẫn theo vai trò nằm ở `src/utils/phien.js`.
- Bọc `/admin` để `CU_DAN` gõ thẳng địa chỉ thì được đưa về `/cu-dan`.
- Trang Hộ khẩu: ADMIN có nút "Cấp tài khoản", hiện mật khẩu tạm một lần kèm nút sao chép.
- Tuân theo `DESIGN.md`, dùng lại `StatusBadge`, `HouseholdNumber`, `Modal`, `Field`.

### Bước 5: Chống trả hai lần và chuẩn bị đưa lên mạng

- **Trả trùng (đã xong):** cư dân bấm "Nộp tiền" ở hai tab có thể trả hai lần, khoản thành `NOP_THUA`. Nếu khoản đang có giao dịch `CHO`, hiện "Đang chờ kết quả" với nút "Kiểm tra lại", và hỏi lại trước khi cho tạo giao dịch mới.
- **Dò mật khẩu (đã xong):** `frontend/nginx.conf` giới hạn `/api/auth/login` theo địa chỉ: 10 lần liền, sau đó 10 lần một phút. Chỉ có tác dụng khi đi qua nginx, nên không mở thẳng cổng 8080 ra ngoài.
- **`VNPAY_GIA_LAP` phải là `false`** khi cho cư dân dùng: trang giả lập cho phép tự bấm "Thanh toán thành công".
- **Thử bằng điện thoại thật (đã quyết định bỏ), khi cần thì:** chạy Docker Compose, mở tunnel HTTPS vào cổng 8088, đặt `WEB_URL` theo địa chỉ tunnel. Các bước ở mục "Mở ra ngoài" của `README.md`.

### Test bắt buộc

1. Cư dân hộ A gọi khoản và giao dịch của hộ B: 404, không có giao dịch nào được tạo.
2. `CU_DAN` gọi từng API của cán bộ: 403.
3. Chưa đổi mật khẩu tạm thì chưa xem và chưa nộp được.
4. Tài khoản đã xoá hoặc hộ đã xoá, dùng token cũ: bị từ chối, kể cả khi số hộ khẩu đã được cấp cho hộ mới.
5. Trả thành công (chế độ giả lập): khoản thành `DA_NOP`, trang Đối soát của kế toán thấy giao dịch.
6. Trả thất bại hoặc huỷ giữa chừng: khoản vẫn `CHUA_NOP`, nộp lại được.
7. Khoản đã nộp hoặc đã huỷ: không tạo được giao dịch mới.

**Xong khi:** từ một tài khoản mới cấp, đi hết đường đăng nhập, đổi mật khẩu, nộp tiền, thấy "Đã nộp" trên màn hình điện thoại, và cả bảy test trên đều xanh.

**Để sau:** quên mật khẩu qua email, xem và báo sai thông tin nhân khẩu, đóng góp tự nguyện online.

## Giai đoạn 4B: Giá trị khác cho người dùng

- **Thông báo qua email (đã xong):** cư dân tự đăng ký email ở cổng cư dân, nhận biên lai PDF sau khi nộp và một lần nhắc trước hạn 3 ngày. Mới thử với máy chủ mail cục bộ; muốn gửi thật thì điền `MAIL_*` trong `backend/.env`. Email chưa có bước xác minh, nên nội dung không ghi họ tên và địa chỉ (biên lai đính kèm thì có).
- **Zalo ZNS (để sau):** cần đăng ký mẫu tin.
- **Báo cáo (đã xong):** xuất Excel danh sách hộ (trang Hộ khẩu), công nợ mọi đợt (trang Thu phí), sổ thu theo ngày nộp (trang Đối soát); biên lai PDF cho cán bộ và cư dân. Biên lai không phải hoá đơn điện tử.
- **Tách hộ, nhập hộ (đã xong):** nút "Tách, nhập" ở trang Hộ khẩu, `POST /api/ho-khau/{id}/tach` và `/nhap`. Mỗi khoản ghi lại những người đã được tính, nên người đổi hộ không bị thu hai lần trong một đợt.
- **Nhập liệu (đã xong):** nhập hộ khẩu, nhân khẩu từ Excel ở trang Hộ khẩu, có file mẫu và bước xem trước lỗi. File còn một lỗi thì không nhập dòng nào.
- **Tự hết hạn tạm trú, tạm vắng (đã xong):** mỗi giờ kiểm tra một lần, đổi trạng thái và ghi nhật ký. Người hết hạn tạm trú về "Thường trú", giống khi bấm hủy tạm trú; ai đã dọn đi thì tổ trưởng vẫn phải xoá khỏi hộ.

## Giai đoạn 5: Mở rộng

- Hoá đơn điện tử, nếu đơn vị thu thuộc diện phải xuất.
- Chuyển từ sandbox sang kênh thật (xem bảng cuối giai đoạn 3).
- Quản lý nhiều tổ dân phố hoặc toà nhà.
- Đăng nhập VNeID: chỉ làm khi được cơ quan quản lý chấp thuận kết nối.

---

## Yêu cầu xuyên suốt

- **Dữ liệu cá nhân:** Luật 91/2025/QH15 có hiệu lực từ 01/01/2026. Đã che CCCD theo vai trò (kế toán chỉ thấy 3 số cuối), không ghi CCCD vào log hay nhật ký biến động. Còn thiếu: ghi vết người xem. Nên có người am hiểu pháp lý rà lại.
- **Khoá bí mật:** khoá VNPAY và JWT chỉ nằm ở biến môi trường.
- **Sao lưu:** sao lưu DB hằng ngày và thử khôi phục nếu đưa vào dùng thật.
- **Giám sát:** cảnh báo khi IPN lỗi liên tiếp hoặc giao dịch chờ quá lâu.

## Nguồn tham khảo

- VNPAY: [thanh toán PAY và IPN](https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html), [truy vấn và hoàn tiền](https://sandbox.vnpayment.vn/apis/docs/truy-van-hoan-tien/querydr&refund.html), [thẻ test](https://sandbox.vnpayment.vn/apis/vnpay-demo/)
- payOS: [API](https://payos.vn/docs/api/), [kiểm tra chữ ký webhook](https://payos.vn/docs/tich-hop-webhook/kiem-tra-du-lieu-voi-signature/)
- SePay: [tích hợp webhook](https://docs.sepay.vn/tich-hop-webhooks.html)
- [Thông tư 64/2024/TT-NHNN](https://thuvienphapluat.vn/van-ban/Tien-te-Ngan-hang/Thong-tu-64-2024-TT-NHNN-trien-khai-giao-dien-lap-trinh-ung-dung-mo-nganh-Ngan-hang-641360.aspx) về Open API ngành ngân hàng
- [Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15](https://thuvienphapluat.vn/van-ban/Bo-may-hanh-chinh/Luat-Bao-ve-du-lieu-ca-nhan-2025-so-91-2025-QH15-625628.aspx)
- [Vòng đời Spring Boot](https://endoflife.date/spring-boot)

Thông tin nhà cung cấp tra ngày 24/12/2026. Kiểm tra lại trước khi triển khai.
