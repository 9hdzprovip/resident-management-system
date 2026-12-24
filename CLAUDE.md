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

**Phân quyền** nằm ở `@PreAuthorize("hasAnyAuthority(...)")` trên từng method của controller; `SecurityConfig` chỉ yêu cầu đăng nhập. Vai trò là chuỗi `ADMIN`, `TOTRUONG` (sửa hộ/nhân khẩu), `KETOAN` (sửa thu phí), không có tiền tố `ROLE_`. Vai trò lấy từ claim `role` trong JWT, không đọc lại DB. Frontend kiểm tra vai trò lần nữa bằng `localStorage.role`: `RequireRole` trong `AppRouter`, menu trong `AdminLayout`, và cờ `canEdit` ở từng trang, nên đổi quyền phải sửa cả hai phía.

**Nhân khẩu kéo theo phí và nhật ký.** `NhanKhauService` là trung tâm: thay đổi nhân khẩu sẽ gọi `BienDongService.log(...)` và `ThuPhiHoKhauService.recalculateForHousehold(...)`. Thêm thao tác mới làm đổi số người trong hộ thì phải gọi cả hai.

**Mô hình thu phí:**
- `thu_phi_ho_khau` chỉ có bản ghi khi hộ đã nộp (`DA_NOP`). `CHUA_NOP` không được lưu, chỉ được dựng khi gọi `/overview`. Vì vậy `recalculateForHousehold` thực tế gần như không cập nhật gì.
- `BAT_BUOC`: `soNguoi × dinhMuc × soThang`, `soThang` đếm theo tháng lịch gồm cả hai đầu. Client không được gửi `tongPhi`.
- `TU_NGUYEN`: client bắt buộc gửi `tongPhi`; `dinhMuc` luôn bằng 0.
- Mỗi hộ một bản ghi cho mỗi đợt, có unique index ở DB.
- Số người tính phí đến từ `NhanKhauRepository.countActiveMembers`.

**Entity giữ khoá ngoại hai kiểu.** `NhanKhau` và `BienDong` ghi qua trường `Long hoKhauId`, còn quan hệ `hoKhau` là chỉ đọc (`insertable = false`). `ThuPhiHoKhau` thì dùng quan hệ thật.

**Xoá hộ khẩu và nhân khẩu là xoá mềm** (`ngay_xoa`). Truy vấn mới phải dùng các hàm `...NgayXoaIsNull` của repository; `findById`/`findAll` vẫn trả bản ghi đã xoá.

**Lỗi API:** ném `BadRequestException` (400), `NotFoundException` (404) hoặc `BusinessException` (422); `GlobalExceptionHandler` đổi thành `{status, message, errors}`. Frontend hiển thị thẳng `err.response.data.message`.

**Cập nhật là partial update qua PUT:** trường `null` nghĩa là giữ nguyên, không có gì thay đổi thì trả 422. Do đó không thể xoá giá trị bằng cách gửi `null`.

**Frontend:** mỗi module có `src/api/<ten>Api.js` và `src/pages/admin/<ten>/`. Tên thư mục trang trùng với đường dẫn route, dạng kebab-case. CSS là toàn cục, nhiều trang định nghĩa lại cùng class (`.btn-add`, `.modal-overlay`), nên thứ tự import trong `AppRouter.jsx` ảnh hưởng giao diện. Đồng bộ tên chủ hộ giữa hộ khẩu và nhân khẩu, và việc tạo hộ kèm chủ hộ (có rollback), đang do `HoKhauPage`/`NhanKhauPage` làm bằng nhiều lời gọi API, không phải backend.

URL backend đọc từ `VITE_API_BASE_URL`, CORS đọc từ `CORS_ALLOWED_ORIGINS`. `docker-compose.yml` chạy cả hệ thống sau nginx ở cổng 8088.

## Kế hoạch

`docs/ROADMAP.md` liệt kê lỗi đã biết (giai đoạn 0) và thiết kế thanh toán qua VNPAY sandbox (không dùng API ngân hàng thật). Đọc trước khi sửa phần thu phí.
