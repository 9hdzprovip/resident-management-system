# Quản Lý Dân Cư – Spring Boot + React (Vite)

Ứng dụng web quản lý dân cư cho tổ dân phố / chung cư, gồm:

- Quản lý **hộ khẩu, nhân khẩu, biến động**
- Quản lý **đợt thu phí** (bắt buộc / tự nguyện)
- Ghi nhận **thu phí hộ khẩu** theo từng đợt
- Quản lý tài khoản, phân quyền theo vai trò (ADMIN / TỔ TRƯỞNG / KẾ TOÁN)

Backend viết bằng **Spring Boot**, frontend là **React + Vite**.  
**Mặc định cả nhóm chạy project trên local (Java + Node + PostgreSQL).**  
Docker chỉ dùng **tuỳ chọn** cho một số máy dev nếu cần.

---

## 1. Cấu trúc project

```text
resident-management-system/
├── backend/                          # Spring Boot API
│   ├── db/schema.sql                 # Schema PostgreSQL (import thủ công)
│   └── src/main/java/com/example/quanlydancu/
│       ├── config/  security/        # CORS, Swagger, JWT
│       ├── controller/  service/  repository/
│       ├── entity/  enums/  dto/{request,response}/
│       └── exception/
├── frontend/                         # React + Vite
│   └── src/
│       ├── api/                      # Gọi REST, mỗi module một file
│       ├── components/               # Component dùng chung
│       ├── layouts/                  # AdminLayout (sidebar)
│       ├── router/                   # AppRouter, ProtectedRoute
│       └── pages/
│           ├── login/
│           └── admin/{dashboard,ho-khau,nhan-khau,bien-dong,dot-thu-phi,thu-phi-ho-khau,tai-khoan}/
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
- Chart.js + react-chartjs-2
- CSS thuần theo từng page
---

## Chạy project trên local

### Yêu cầu:

- Java 17 hoặc 21 (Java 25 chưa build được với Lombok hiện tại)
- Maven 3+
- Node.js 20+ và npm
- PostgreSQL
### Chuẩn bị database:
1.	Tạo database quanlydancu trong PostgreSQL.
2.	Import file:
```
backend/db/schema.sql
```
3.	Kiểm tra cấu hình DB trong:
```
# backend/src/main/resources/application.properties
spring.datasource.url=jdbc:postgresql://localhost:5432/quanlydancu
spring.datasource.username=postgres
spring.datasource.password=123456

spring.jpa.hibernate.ddl-auto=none
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.properties.hibernate.format_sql=true
```

### Start backend
```
cd backend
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

## Phân quyền & tài khoản mẫu

### Hệ thống dùng 3 vai trò:
- ADMIN
	- 	Full CRUD tất cả module
	- 	Quản lý tài khoản
- TOTRUONG
    - Toàn quyền trên Hộ khẩu / Nhân khẩu
    - Chỉ được xem các module thu phí
- KETOAN
    - Chỉ được xem Hộ khẩu / Nhân khẩu
    - Full CRUD các module thu phí (Đợt thu phí, Thu phí hộ khẩu)

### Tạo tài khoản đầu tiên
`backend/db/schema.sql` chỉ tạo bảng, **không có dữ liệu mẫu**. Sau khi chạy backend, tạo tài khoản ADMIN:
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123","role":"ADMIN"}'
```
> ⚠️ Endpoint này đang mở công khai, ai cũng tạo được ADMIN. Không đưa lên mạng trước khi xử lý mục 0.1 trong [docs/ROADMAP.md](docs/ROADMAP.md).

## Tài liệu tham khảo
- [docs/ROADMAP.md](docs/ROADMAP.md): lộ trình nâng cấp
- Swagger UI: http://localhost:8080/swagger-ui/index.html
