# Quản Lý Dân Cư – Spring Boot + React (Vite)

Ứng dụng web quản lý dân cư cho tổ dân phố / chung cư, gồm:

- Quản lý **hộ khẩu, nhân khẩu, biến động**
- Quản lý **đợt thu phí** (bắt buộc / tự nguyện)
- Ghi nhận **thu phí hộ khẩu** theo từng đợt, bằng tiền mặt hoặc qua **sandbox của SePay hoặc VNPAY**
- **Đối soát** giao dịch
- **Nhập** hộ khẩu, nhân khẩu từ file Excel mẫu
- **Báo cáo** Excel (danh sách hộ, công nợ, sổ thu) và **biên lai** PDF
- **Cổng cư dân**: người dân đăng nhập bằng số hộ khẩu, xem khoản phải nộp và trả qua VNPAY
- Quản lý tài khoản, phân quyền theo vai trò (ADMIN / TỔ TRƯỞNG / KẾ TOÁN / CƯ DÂN)

Backend viết bằng **Spring Boot**, frontend là **React + Vite**.  
**Mặc định cả nhóm chạy project trên local (Java + Node + PostgreSQL).**  
Docker chỉ dùng **tuỳ chọn** cho một số máy dev nếu cần.

---

## 1. Cấu trúc project

```text
resident-management-system/
├── backend/                          # Spring Boot API
│   ├── src/main/resources/db/migration/  # Schema (Flyway)
│   └── src/main/java/com/example/quanlydancu/
│       ├── config/  security/        # CORS, Swagger, JWT
│       ├── controller/  service/  repository/
│       ├── entity/  enums/  dto/{request,response}/
│       ├── payment/                  # VNPAY, đối soát
│       ├── baocao/                   # Xuất Excel, biên lai PDF
│       ├── nhaplieu/                 # Nhập hộ khẩu, nhân khẩu từ Excel
│       ├── thongbao/                 # Email biên lai, nhắc hạn
│       └── exception/
├── frontend/                         # React + Vite
│   └── src/
│       ├── api/                      # Gọi REST, mỗi module một file
│       ├── components/               # Component dùng chung
│       ├── layouts/                  # AdminLayout (sidebar)
│       ├── router/                   # AppRouter, ProtectedRoute
│       └── pages/
│           ├── login/
│           └── admin/{dashboard,ho-khau,nhan-khau,bien-dong,dot-thu-phi,thu-phi-ho-khau,
│                  thanh-toan,doi-soat,tai-khoan}/
├── docs/ROADMAP.md                   # Lộ trình nâng cấp
├── CLAUDE.md                         # Hướng dẫn cho Claude Code
└── README.md
```

## Công nghệ sử dụng

### Backend
- Java 17
- Spring Boot 3 (Web, Security, Validation)
- Spring Data JPA, Hibernate
- PostgreSQL
- JWT Authentication

### Frontend
- React + Vite
- React Router DOM
- Axios
- CSS thuần, component dùng chung trong `src/components/ui` (xem DESIGN.md)
---

## Chạy project trên local

### Yêu cầu:

- Java 17 trở lên
- Maven 3+
- Node.js 20+ và npm
- PostgreSQL
### Chuẩn bị database:
1.	Tạo database quanlydancu trong PostgreSQL.
2.	Không cần import SQL: bảng được Flyway tạo khi backend khởi động.
3.	Nếu tài khoản PostgreSQL khác `postgres/123456`, sửa trong `backend/.env` (tạo ở bước dưới).

### Start backend
```
cd backend
cp .env.example .env    # rồi điền JWT_SECRET và ADMIN_PASSWORD
mvn spring-boot:run
# hoặc ./mvnw spring-boot:run nếu dùng wrapper
```
Backend chạy tại: http://localhost:8080.

### Start frontend
```
cd frontend
npm install
npm run dev
```
Frontend dev server: http://localhost:5173.

## Chạy bằng Docker
```
cp backend/.env.example backend/.env    # rồi điền JWT_SECRET và ADMIN_PASSWORD
docker compose up -d --build
```
Mở http://localhost:8088.

## Thử thanh toán online
Chọn một trong ba cách trong `backend/.env`, rồi khởi động lại backend:

- **Giả lập, không cần đăng ký:** đặt `VNPAY_GIA_LAP=true`. Không bật khi đưa lên mạng.
- **Sandbox của SePay:** ở my.sepay.vn vào Cổng thanh toán > Đăng ký > Sandbox, đặt `KENH_ONLINE=SEPAY`, điền `SEPAY_MERCHANT_ID` và `SEPAY_SECRET_KEY`. SePay chỉ quay về địa chỉ công khai nên phải mở tunnel (mục dưới).
- **Sandbox của VNPAY:** đăng ký tại https://sandbox.vnpayment.vn/devreg/, điền `VNPAY_TMN_CODE` và `VNPAY_HASH_SECRET` nhận qua email. Thẻ thử có trong [docs/ROADMAP.md](docs/ROADMAP.md).

### Mở ra ngoài để thử bằng điện thoại và nhận IPN
Dùng bản Docker, một tunnel vào cổng 8088 là đủ cho cả web lẫn IPN:

1. Đăng ký [ngrok](https://dashboard.ngrok.com), lấy địa chỉ cố định ở mục Domains, rồi chạy `ngrok http 8088 --url=<địa chỉ đó>`.
2. Tạo file `.env` ở thư mục gốc (không phải `backend/.env`) có dòng `WEB_URL=https://<địa chỉ đó>`, không có dấu `/` ở cuối.
3. Trong `backend/.env`, đặt `VNPAY_GIA_LAP=false` và điền khoá của cổng đang dùng. IPN URL khai báo với SePay là `https://<địa chỉ đó>/api/thanh-toan/sepay/ipn`, với VNPAY là `https://<địa chỉ đó>/api/thanh-toan/vnpay/ipn`.
4. Chạy lại `docker compose up -d --build`.

Vào trang Thu Phí Hộ Khẩu, chọn một đợt bắt buộc, bấm "Thu online" ở hộ chưa nộp. Kết quả xem ở trang Đối Soát.

## Gửi email cho cư dân
Điền `MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` trong `backend/.env` rồi khởi động lại backend; để trống `MAIL_HOST` là tắt. Dùng Gmail thì phải tạo mật khẩu ứng dụng. Cư dân tự nhập email ở cuối trang chính của cổng cư dân.

Thử trên máy mà không gửi ra ngoài: `docker run --rm -p 1025:1025 -p 8025:8025 axllent/mailpit`, đặt `MAIL_HOST=localhost`, `MAIL_PORT=1025`, `MAIL_AUTH=false`, `MAIL_FROM=thu@example.com`, rồi xem thư ở http://localhost:8025.

## Kiểm thử
```
cd backend && ./mvnw test      # cần Docker đang chạy
cd frontend && npm test && npm run lint
```

## Phân quyền

### Hệ thống dùng 4 vai trò:
- ADMIN
	- 	Full CRUD tất cả module
	- 	Quản lý tài khoản
- TOTRUONG
    - Toàn quyền trên Hộ khẩu / Nhân khẩu
    - Chỉ được xem các module thu phí
- KETOAN
    - Chỉ được xem Hộ khẩu / Nhân khẩu
    - Full CRUD các module thu phí (Đợt thu phí, Thu phí hộ khẩu)
- CU_DAN
    - Chỉ xem và nộp các khoản của hộ mình, ở `/cu-dan`
    - ADMIN cấp bằng nút "Cấp tài khoản" ở trang Hộ khẩu. Tên đăng nhập là số hộ khẩu, mật khẩu tạm phải đổi ở lần đầu

### Tài khoản đầu tiên
Database mới không có dữ liệu mẫu. Đặt `ADMIN_PASSWORD` trong `backend/.env`, backend tự tạo tài khoản ADMIN khi khởi động nếu chưa có. Các tài khoản khác do ADMIN tạo trong trang Tài khoản.

## Làm tiếp trên máy khác
```
git fetch
git switch main
git pull
cd frontend && npm ci
```
`backend/.env` không nằm trong git, máy mới phải tạo lại theo mục "Start backend". Muốn thử nộp tiền thì đặt `VNPAY_GIA_LAP=true`.

### Skill thiết kế giao diện cho Claude Code
Giao diện được làm bằng skill [impeccable](https://github.com/pbakaus/impeccable) (bản 4.13.20). Skill không nằm trong repo, cài ở thư mục gốc của project:
```
npx impeccable install --providers=claude --scope=project --no-hooks
```
Cài xong thì mở lại Claude Code. Bỏ `--no-hooks` nếu muốn skill tự kiểm tra mỗi khi sửa file giao diện.

- Gọi skill: gõ `/impeccable` kèm yêu cầu, ví dụ `/impeccable polish trang Thu phí`.
- Skill đọc `PRODUCT.md` và `DESIGN.md` để giữ đúng phong cách, nên không cần chạy lại `/impeccable init`.
- Không bắt buộc: thiếu skill thì web vẫn chạy bình thường.

Giai đoạn 0 đến 4B trong [docs/ROADMAP.md](docs/ROADMAP.md) đã xong, trừ Zalo ZNS. Giai đoạn 5 chỉ làm khi có nhu cầu thật.

## Tài liệu tham khảo
- [docs/ROADMAP.md](docs/ROADMAP.md): lộ trình nâng cấp
- Swagger UI: http://localhost:8080/swagger-ui/index.html
