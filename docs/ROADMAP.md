# Lộ trình nâng cấp

Hiện trạng: Spring Boot 3.3.5 + React 19 + PostgreSQL, chưa có test, thu phí ghi nhận thủ công.
Đích đến: hộ dân thanh toán online, hệ thống tự gạch nợ, kế toán chỉ xử lý ngoại lệ. Phần thanh toán dùng **VNPAY sandbox**, không cần API ngân hàng thật.

| Giai đoạn | Nội dung | Vì sao ở vị trí này |
|---|---|---|
| 0 | Vá bảo mật và lỗi tính phí | Đang sai tiền và ai cũng tự tạo được ADMIN |
| 1 | Nền tảng: migration, test, CI, nâng phiên bản | Cần có trước khi làm thanh toán |
| 2 | Khoản phải thu (công nợ) | Chưa có thứ để gắn mã thanh toán |
| 3 | Thanh toán online: VNPAY sandbox, IPN, đối soát | Mục tiêu chính |
| 4 | Thông báo, cổng cư dân, báo cáo | Dùng dữ liệu từ giai đoạn 2 và 3 |
| 5 | Mở rộng | Khi có nhu cầu thật |

Giai đoạn 0, 1, 2 là điều kiện bắt buộc của giai đoạn 3.

---

## Giai đoạn 0: Vá gấp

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

- **Migration:** dùng Flyway, lấy `backend/db/schema.sql` làm bản đầu. Đặt `ddl-auto=validate`.
- **Ràng buộc DB:** unique `(ho_khau_id, dot_thu_phi_id)`. Hiện chỉ kiểm tra trong code nên hai request đồng thời có thể ghi trùng.
- **Test:** JUnit + Testcontainers cho công thức phí và phân quyền; Vitest cho phần validate CCCD.
- **CI:** GitHub Actions chạy test, lint, build. ESLint hiện báo 24 lỗi, chủ yếu do `return <NoPermission/>` đứng trước `useEffect`; đưa kiểm tra quyền lên router là hết phần lớn.
- **Phiên bản:** Spring Boot 3.3 đã hết hỗ trợ. Lên 3.5 trước, có test rồi mới lên 4.x. Nâng JJWT 0.11 cùng lúc.
- **Cấu hình:** DB, CORS và `VITE_API_BASE_URL` đọc từ môi trường. URL API đang viết cứng ở `apiClient.js` và `LoginPage.jsx`.
- **Docker Compose:** đưa vào repo (hiện bị `.gitignore`), gồm db, backend, frontend.
- **Nhật ký:** thêm `nguoi_thuc_hien` vào `bien_dong`. Hiện không biết ai đã sửa.
- **Hiệu năng:** `GET /api/ho-khau` chạy một truy vấn cho mỗi hộ; thêm phân trang và gộp truy vấn.

## Giai đoạn 2: Khoản phải thu

Hiện `thu_phi_ho_khau` chỉ có bản ghi **sau khi** hộ đã nộp, còn "chưa nộp" được tính tạm khi xem tổng quan. Muốn thanh toán online thì số tiền phải được chốt và có mã trước khi thu.

```text
dot_thu_phi 1──n khoan_phai_thu 1──n giao_dich_thanh_toan
                                          │
                         webhook_su_kien ─┘ (bản gốc VNPAY gửi về)
```

| Bảng | Cột chính |
|---|---|
| `khoan_phai_thu` | hộ, đợt, `so_tien` (số nguyên VND), `ma_thanh_toan` unique, `han_nop`, `trang_thai` |
| `giao_dich_thanh_toan` | khoản phải thu, `kenh` (TIEN_MAT, VNPAY), `ma_giao_dich` (là `vnp_TxnRef`), số tiền, trạng thái, thời điểm; unique `(kenh, ma_giao_dich)` |
| `webhook_su_kien` | kênh, payload gốc, chữ ký hợp lệ hay không, trạng thái xử lý, lỗi |

- Trạng thái: `CHUA_NOP → NOP_THIEU → DA_NOP`, thêm `NOP_THUA`, `DA_HUY`.
- Nút "Phát hành" trên đợt thu tạo khoản phải thu cho mọi hộ và **chốt số tiền**. Nhân khẩu đổi sau đó thì tạo khoản điều chỉnh, không sửa khoản cũ.
- Thu tiền mặt cũng đi qua `giao_dich_thanh_toan` để chỉ có một nguồn số liệu.
- Không xoá giao dịch. Ghi sai thì tạo giao dịch đảo.

## Giai đoạn 3: Thanh toán online qua VNPAY sandbox

Phạm vi là đồ án nên chỉ chạy trên **sandbox**: không có tiền thật, không cần hợp đồng ngân hàng. Code viết sau một interface để sau này đổi sang kênh thật mà không sửa nghiệp vụ.

### Chuẩn bị

1. Đăng ký merchant test tại `https://sandbox.vnpayment.vn/devreg/`, nhận `vnp_TmnCode` và `vnp_HashSecret` qua email.
2. Đặt vào biến môi trường, không commit:
   ```properties
   VNPAY_TMN_CODE=
   VNPAY_HASH_SECRET=
   VNPAY_PAY_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
   VNPAY_RETURN_URL=http://localhost:5173/admin/thanh-toan/ket-qua
   ```
   Một số repo gần đây dùng tên miền `sandbox.vnpaytest.vn`, chưa thấy VNPAY xác nhận. **Lấy URL đúng như trong email đăng ký.**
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
├── PaymentGateway            # createPaymentUrl, verifyCallback, queryStatus
├── VnpayGateway
├── PaymentController         # tạo URL, xem trạng thái
├── VnpayIpnController        # permitAll, bảo vệ bằng chữ ký
└── PaymentReconcileJob       # hỏi lại các giao dịch chờ bằng querydr
```

| Endpoint | Quyền |
|---|---|
| `POST /api/khoan-phai-thu/{id}/thanh-toan` | ADMIN, KETOAN |
| `GET /api/khoan-phai-thu/{id}/trang-thai` | Mọi vai trò |
| `GET /api/payments/vnpay/ipn` | Công khai, kiểm tra chữ ký |
| `GET /api/doi-soat?tuNgay=&denNgay=` | ADMIN, KETOAN |

### Chỗ dễ sai

- `vnp_Amount` là số tiền **nhân 100**. `dinhMuc` đang có 2 chữ số thập phân nên phải làm tròn về đồng lúc phát hành.
- `vnp_TxnRef` không được trùng trong ngày. Mỗi lần bấm thanh toán tạo một mã mới, không dùng thẳng id khoản thu.
- `vnp_CreateDate` và `vnp_ExpireDate` theo GMT+7. Chỉ định `Asia/Ho_Chi_Minh`, đừng dùng giờ máy chủ.
- Không gạch nợ ở ReturnURL, vì người dùng có thể đóng trình duyệt hoặc sửa URL.
- `validatePaymentDate` đang từ chối ngày thu ngoài đợt. Đã thanh toán thành công thì phải ghi nhận và đánh dấu nộp trễ.
- `create()` cần người dùng đăng nhập, IPN thì không có. Tách phần ghi nhận thanh toán ra khỏi `Authentication`.
- Hai giao dịch cùng thành công cho một khoản: ghi cả hai, chuyển `NOP_THUA`, kế toán xử lý.
- `vnp_OrderInfo` không chứa họ tên hay CCCD.

### Thứ tự làm

1. `PaymentGateway` với bản giả lập, chạy trọn luồng trên máy.
2. `VnpayGateway`: tạo URL, kiểm tra chữ ký, có unit test với bộ tham số mẫu.
3. IPN và trang kết quả, thử qua tunnel với cả 5 thẻ ở trên.
4. Job `querydr` và màn hình đối soát.

**Xong khi:** thẻ thành công thì khoản chuyển "Đã nộp"; bốn thẻ lỗi thì vẫn "Chưa nộp"; gọi lại một IPN 10 lần chỉ ghi một giao dịch; sửa một ký tự trong URL thì trả `97`; tắt tunnel thì job vẫn gạch nợ được.

### Tuỳ chọn: dùng thật sau này

| Kênh | Khi nào dùng | Lưu ý |
|---|---|---|
| VNPAY bản thật | Giữ nguyên code, đổi khoá và URL | Phải ký hợp đồng merchant |
| payOS | Muốn QR chuyển khoản theo từng khoản | Chữ ký HMAC-SHA256, có SDK Java `vn.payos:payos-java` |
| SePay | Muốn một QR cố định cho mỗi hộ | Khớp theo nội dung chuyển khoản, chống trùng theo `id` |
| API trực tiếp của ngân hàng | Quy mô lớn, có pháp nhân | Thông tư 64/2024/TT-NHNN yêu cầu hợp đồng với ngân hàng |

## Giai đoạn 4: Giá trị cho người dùng

- **Thông báo:** nhắc hạn và gửi biên nhận qua email trước, Zalo ZNS sau (cần đăng ký mẫu tin).
- **Cổng cư dân:** vai trò `CU_DAN` gắn với một hộ, chỉ xem dữ liệu hộ mình và tự thanh toán. Mọi truy vấn phải lọc theo hộ ở backend.
- **Báo cáo:** xuất Excel danh sách hộ, công nợ, sổ thu; biên lai PDF.
- **Nhập liệu:** import hộ khẩu, nhân khẩu từ Excel, có bước xem trước lỗi.
- **Nghiệp vụ còn thiếu:** tách hộ, nhập hộ (enum có sẵn `TACH_HO`, `NHAP_HO` nhưng chưa có chức năng); tự hết hạn tạm trú, tạm vắng.

## Giai đoạn 5: Mở rộng

- Hoá đơn điện tử, nếu đơn vị thu thuộc diện phải xuất.
- Chuyển từ sandbox sang kênh thật (xem bảng cuối giai đoạn 3).
- Quản lý nhiều tổ dân phố hoặc toà nhà.
- Đăng nhập VNeID: chỉ làm khi được cơ quan quản lý chấp thuận kết nối.

---

## Yêu cầu xuyên suốt

- **Dữ liệu cá nhân:** Luật 91/2025/QH15 có hiệu lực từ 01/01/2026. Che CCCD theo vai trò (kế toán hiện xem được đầy đủ), không ghi CCCD vào log hay nhật ký biến động, ghi vết người xem. Nên có người am hiểu pháp lý rà lại.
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
