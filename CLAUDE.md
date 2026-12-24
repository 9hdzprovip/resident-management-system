# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Hệ thống quản lý dân cư (hộ khẩu, nhân khẩu, biến động, thu phí). `backend/` là Spring Boot 3.3 + PostgreSQL, `frontend/` là React 19 + Vite. Tên miền nghiệp vụ, thông báo lỗi và giao diện đều bằng tiếng Việt.

## Lệnh

Backend (chạy trong `backend/`):

```bash
./mvnw spring-boot:run                             # http://localhost:8080, Swagger: /swagger-ui/index.html
./mvnw package -DskipTests
./mvnw test                                        # cần Docker đang chạy (Testcontainers)
./mvnw test -Dtest=TenClass#tenMethod              # một test
```

Frontend (chạy trong `frontend/`):

```bash
npm ci
npm run dev        # http://localhost:5173
npm run build
npm run lint
npm test           # Vitest; một file: npx vitest run src/utils/cccd.test.js
```

- Test tích hợp kế thừa `IntegrationTest`: gọi API qua MockMvc trên PostgreSQL thật, dữ liệu được dọn trước mỗi test.
- Cần `backend/.env` (chép từ `.env.example`) có `JWT_SECRET`, thiếu thì không khởi động. `ADMIN_PASSWORD` dùng để tạo ADMIN đầu tiên.
- Schema do Flyway quản lý (`src/main/resources/db/migration`), `ddl-auto=validate`. Đổi entity thì thêm file `V<n>__*.sql` mới, không sửa file cũ. DB cũ import tay được coi là đang ở V1.

## Kiến trúc

**Phân quyền** nằm ở `@PreAuthorize("hasAnyAuthority(...)")` trên từng method của controller; `SecurityConfig` chỉ yêu cầu đăng nhập. Vai trò là chuỗi `ADMIN`, `TOTRUONG` (sửa hộ/nhân khẩu), `KETOAN` (sửa thu phí), `CU_DAN` (gắn với một hộ qua `tai_khoan.ho_khau_id`, không được vào API của cán bộ), không có tiền tố `ROLE_`. Vai trò lấy từ claim `role` trong JWT, không đọc lại DB. Riêng `/api/cu-dan/**` đọc lại tài khoản từ DB ở mỗi request: hàm mới trong `CuDanService` phải lấy hộ qua `hoCuaToi`, không nhận `hoKhauId` từ client. Frontend kiểm tra vai trò lần nữa bằng `localStorage.role`: `RequireRole` trong `AppRouter`, menu trong `AdminLayout`, và cờ `canEdit` ở từng trang, nên đổi quyền phải sửa cả hai phía.

**Nhật ký:** thao tác làm đổi nhân khẩu hoặc hộ khẩu phải gọi `BienDongService.log(...)`.

**Hết hạn tạm trú, tạm vắng:** `HetHanCuTruJob` chỉ đổi `trang_thai`, giữ nguyên các ngày đã đăng ký, vì đợt thu đã kết thúc vẫn tính số người theo ngày cuối đợt.

**Tách hộ, nhập hộ** nằm ở `TachNhapHoService`, mỗi thao tác là một transaction có khoá dòng hộ khẩu. Tách: đúng một chủ hộ mới đủ 18 tuổi, chủ hộ cũ ở lại. Nhập: chuyển mọi người rồi xoá mềm hộ cũ kèm tài khoản cư dân, bị chặn nếu hộ cũ còn khoản `CHUA_NOP`.

**CCCD:** chỉ ADMIN và TOTRUONG thấy số đầy đủ và tìm được theo số; vai trò khác nhận số đã che từ backend (`Cccd.theoVaiTro`). Không ghi số đầy đủ vào nhật ký hay log, dùng `Cccd.che`.

**Mô hình thu phí:**
- `thu_phi_ho_khau` là **khoản phải thu**, số tiền được chốt lúc tạo (phát hành đợt, thu tiền mặt hoặc tạo giao dịch VNPAY). Nhân khẩu đổi sau đó không làm đổi khoản đã chốt. Hộ chưa có khoản thì `/overview` dựng dòng `CHUA_NOP` tạm tính, `id` là null.
- `giao_dich_thanh_toan` ghi mọi lần trả tiền. `GhiNhanThanhToanService` là nơi duy nhất được chuyển khoản sang `DA_NOP`/`NOP_THUA`.
- Xoá khoản thu là chuyển sang `DA_HUY`. Truy vấn khoản phải loại `DA_HUY` (các hàm `...TrangThaiNot`). Mỗi hộ chỉ có một khoản chưa hủy cho mỗi đợt, có unique index ở DB.
- `BAT_BUOC`: `soNguoi × dinhMuc × soThang`, làm tròn về đồng, `soThang` đếm theo tháng lịch gồm cả hai đầu. Client không được gửi `tongPhi`.
- `TU_NGUYEN`: client bắt buộc gửi `tongPhi`; `dinhMuc` luôn bằng 0; không trả online được.
- Người phải tính phí đến từ các truy vấn `nguoiPhaiTinhPhi` trong `NhanKhauRepository`. Khoản bắt buộc lưu lại id từng người đã tính (`thu_phi_nhan_khau`); ai đã nằm trong một khoản chưa hủy của đợt thì không bị tính lại khi đổi hộ. Hộ không có ai phải tính thì `/overview` vẫn liệt kê nhưng không đếm vào `tongHo`.

**Thanh toán online** nằm ở package `payment`. Mỗi cổng là một `CongThanhToan` (`VnpayGateway`, `SepayGateway`); `KENH_ONLINE` chọn cổng cho giao dịch mới, giao dịch cũ vẫn hỏi đúng cổng đã tạo ra nó. Mọi kết quả đi qua `ThanhToanOnlineService.xuLyKetQua`. IPN của VNPAY xác thực bằng chữ ký; IPN của SePay không được tin, chỉ là lời nhắc để backend tự hỏi lại API đơn hàng; trang ReturnURL ở frontend chỉ hỏi kết quả, không gạch nợ. Mọi thời điểm gửi VNPAY theo GMT+7. `VNPAY_GIA_LAP=true` bật trang giả lập để thử không cần tài khoản sandbox (test cũng dùng chế độ này).

**Báo cáo** nằm ở package `baocao`: Excel qua `BangTinh` (Apache POI), biên lai PDF qua `BienLaiService` (OpenPDF, font Barlow trong `resources/fonts`). Danh sách hộ lấy từ `HoKhauService` để CCCD được che theo vai trò. Cư dân tải được biên lai của hộ mình nên không in tên đăng nhập hay ghi chú của cán bộ. Frontend tải file bằng `taiTep` và `DownloadButton`.

**Nhập Excel** nằm ở package `nhaplieu`: `/kiem-tra` chỉ đọc thử và trả danh sách ô sai, `POST /api/nhap-lieu` kiểm tra lại rồi ghi cả file trong một transaction qua `HoKhauService`/`NhanKhauService`. Tên cột trùng với file xuất của báo cáo, đổi tên cột phải đổi cả hai nơi. Người nhập vào luôn là thường trú.

**Email cho cư dân** nằm ở package `thongbao`: `EmailJob` mỗi phút quét khoản cần báo, xếp vào bảng `thu_dien_tu` rồi gửi, lỗi thì thử lại. Phần thanh toán không gọi tới email. Địa chỉ nằm ở `tai_khoan.email` của tài khoản `CU_DAN` và chỉ đọc lúc gửi, không chép vào hàng đợi hay log. `MAIL_HOST` để trống là tắt.

**Entity giữ khoá ngoại hai kiểu.** `NhanKhau` và `BienDong` ghi qua trường `Long hoKhauId`, còn quan hệ `hoKhau` là chỉ đọc (`insertable = false`). `ThuPhiHoKhau` thì dùng quan hệ thật.

**Xoá hộ khẩu và nhân khẩu là xoá mềm** (`ngay_xoa`). Truy vấn mới phải dùng các hàm `...NgayXoaIsNull` của repository; `findById`/`findAll` vẫn trả bản ghi đã xoá.

**Phân trang:** `GET /api/bien-dong` trả `TrangDto` (`{duLieu, trang, kichThuoc, tongSo}`, `trang` từ 1). Các danh sách khác vẫn trả đủ vì frontend cần toàn bộ để đếm và lọc; `DataTable` tự chia trang.

**Lỗi API:** ném `BadRequestException` (400), `NotFoundException` (404) hoặc `BusinessException` (422); `GlobalExceptionHandler` đổi thành `{status, message, errors}`. Frontend hiển thị `errors` nếu có, không thì `message`.

**Cập nhật là partial update qua PUT:** trường `null` nghĩa là giữ nguyên, không có gì thay đổi thì trả 422. Do đó không thể xoá giá trị bằng cách gửi `null`.

**Cổng cư dân** ở `/cu-dan` (`CuDanLayout`, `src/pages/cu-dan/`), làm cho điện thoại trước. `src/utils/phien.js` lo phiên đăng nhập và trang chủ theo vai trò; `ProtectedRoute khuVuc` đưa người vào nhầm khu vực về đúng trang. VNPAY luôn trả về `/thanh-toan/ket-qua`, trang này chuyển tiếp theo vai trò.

**Frontend:** mỗi module có `src/api/<ten>Api.js` và `src/pages/admin/<ten>/`. Tên thư mục trang trùng với đường dẫn route, dạng kebab-case. Giao diện theo `DESIGN.md`: token ở `src/index.css`, class dùng chung ở `src/styles/ui.css`, component ở `src/components/ui/` (`DataTable`, `Modal`, `Field`, `HouseholdNumber`...); CSS của trang chỉ chứa bố cục riêng. Không dùng `alert()`/`confirm()` mà dùng `useFeedback()`; lỗi API hiển thị qua `apiErrorMessage` (`src/utils/apiError.js`). Đồng bộ tên chủ hộ giữa hộ khẩu và nhân khẩu, và việc tạo hộ kèm chủ hộ (có rollback), đang do `HoKhauPage`/`NhanKhauPage` làm bằng nhiều lời gọi API, không phải backend.

URL backend đọc từ `VITE_API_BASE_URL`, CORS đọc từ `CORS_ALLOWED_ORIGINS`. `docker-compose.yml` chạy cả hệ thống sau nginx ở cổng 8088; đặt `WEB_URL` khi mở qua tunnel. Giới hạn đăng nhập nằm ở `frontend/nginx.conf`.

## Kế hoạch

`docs/ROADMAP.md`: giai đoạn 0 đến 4B đã có code (trừ Zalo ZNS), SePay đã thử với sandbox thật, VNPAY thì chưa; giai đoạn 5 để khi có nhu cầu thật. Đọc trước khi sửa phần thu phí.

Giao diện được làm bằng skill `impeccable`, không nằm trong repo. Cách cài ở mục "Làm tiếp trên máy khác" của `README.md`.
