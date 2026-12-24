# Lộ trình nâng cấp

Hiện trạng: giai đoạn 0 đến 3 đã làm trên nhánh `feature/nang-cap`. Chưa thử với sandbox thật của VNPAY, mới thử bằng trang giả lập trong ứng dụng.
Đích đến: hộ dân thanh toán online, hệ thống tự gạch nợ, kế toán chỉ xử lý ngoại lệ. Phần thanh toán dùng **VNPAY sandbox**, không cần API ngân hàng thật.

| Giai đoạn | Nội dung | Vì sao ở vị trí này | Trạng thái |
|---|---|---|---|
| 0 | Vá bảo mật và lỗi tính phí | Đang sai tiền và ai cũng tự tạo được ADMIN | Xong |
| 1 | Nền tảng: migration, test, CI, nâng phiên bản | Cần có trước khi làm thanh toán | Xong |
| 2 | Khoản phải thu (công nợ) | Chưa có thứ để gắn mã thanh toán | Xong |
| 3 | Thanh toán online: VNPAY sandbox, IPN, đối soát | Mục tiêu chính | Xong, còn thử sandbox thật |
| 4 | Thông báo, cổng cư dân, báo cáo | Dùng dữ liệu từ giai đoạn 2 và 3 | Chưa làm |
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

**Đã xong**, trừ phân trang (truy vấn N+1 đã gộp). Các mục dưới mô tả hiện trạng trước khi làm. Chưa lên Spring Boot 4.x.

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

**Đã có code và test tự động.** Phạm vi là đồ án nên chỉ chạy trên **sandbox**: không có tiền thật, không cần hợp đồng ngân hàng.

Chưa đăng ký sandbox thì đặt `VNPAY_GIA_LAP=true` trong `backend/.env`: ứng dụng tự đóng vai VNPAY, có trang chọn kết quả và gửi IPN có chữ ký. Ai mở được trang này đều tự xác nhận được thanh toán, nên không bật khi đưa lên mạng.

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
├── VnpayGateway             # tạo URL, kiểm tra chữ ký, querydr
├── ThanhToanVnpayService    # tạo giao dịch, xử lý kết quả
├── GhiNhanThanhToanService  # nơi duy nhất chuyển khoản sang đã nộp
├── ThanhToanController      # các endpoint bên dưới
├── DoiSoatJob               # 5 phút một lần, hỏi lại giao dịch còn chờ
└── GiaLapVnpayController    # chỉ có khi VNPAY_GIA_LAP=true
```

| Endpoint | Quyền |
|---|---|
| `POST /api/dot-thu-phi/{id}/phat-hanh` | ADMIN, KETOAN |
| `POST /api/thanh-toan/vnpay` | ADMIN, KETOAN |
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
