# Quản Lý Dân Cư - Backend API

REST API Spring Boot phục vụ hệ thống quản lý dân cư, hỗ trợ quản lý hộ khẩu, nhân khẩu và thu phí tự động.

## 🚀 Tính năng chính
- Quản lý hộ khẩu, nhân khẩu và lịch sử biến động
- Quản lý đợt thu phí bắt buộc/tự nguyện và thống kê tổng quan
- Ghi nhận thanh toán từng hộ khẩu với tái tính toán trực tiếp
- Xác thực JWT, phân quyền theo vai trò và ghi log bảo mật
- Tài liệu API đầy đủ bằng Swagger/OpenAPI

## 🛠️ Tech Stack
- Java 17, Spring Boot 3.3.x, Spring Security + JWT
- PostgreSQL 16, Maven 3.9+
- Docker & Docker Compose (tùy chọn)

## 📋 Yêu cầu hệ thống
- Java 17+
- Maven 3.9+
- PostgreSQL 16 (hoặc Docker)
- Docker + Docker Compose nếu chạy toàn bộ stack

## ⚙️ Cài đặt
### Cách 1: Docker Compose (backend + database)
```bash
docker compose up -d
```
Truy cập API tại `http://localhost:8080`, Swagger UI tại `http://localhost:8080/swagger-ui/index.html`.

### Cách 2: Backend local + PostgreSQL Docker
```bash
docker compose up db -d       # chỉ bật database
./mvnw spring-boot:run        # chạy backend từ IDE hoặc terminal
```

### Cách 3: Cài đặt thủ công
1. Cài PostgreSQL 16 và tạo DB `QuanLyDanCu`
2. Không cần chạy SQL, Flyway tạo bảng khi khởi động
3. Điều chỉnh `src/main/resources/application.properties` nếu cần
4. Khởi động bằng `./mvnw spring-boot:run`

## 📚 Tài liệu
- `docs/API_REFERENCE.md` – danh sách endpoint
- `docs/ARCHITECTURE_OVERVIEW.md` – kiến trúc tổng quan
- `docs/BUSINESS_RULES.md` – quy tắc tính phí & nghiệp vụ

## 🧪 Kiểm thử
```bash
./mvnw test                      # unit tests
./test/test-voluntary-fees.sh    # kịch bản phí tự nguyện
./test/manual-recalc-test.sh     # kịch bản tái tính toán
```

### Swagger UI
Dùng Swagger UI để tương tác nhanh và xem schema chuẩn.

### Ví dụ cURL
#### Đăng nhập
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"tenDangNhap":"admin","matKhau":"admin123"}'
```

#### Tạo đợt thu phí bắt buộc
```bash
curl -X POST http://localhost:8080/api/dot-thu-phi \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
        "tenDot": "Phí vệ sinh Q1/2025",
        "loai": "BAT_BUOC",
        "ngayBatDau": "2025-01-01",
        "ngayKetThuc": "2025-03-31",
        "dinhMuc": 6000
      }'
```

#### Tạo đợt thu phí tự nguyện
```bash
curl -X POST http://localhost:8080/api/dot-thu-phi \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
        "tenDot": "Ủng hộ Tết 2025",
        "loai": "TU_NGUYEN",
        "ngayBatDau": "2025-01-01",
        "ngayKetThuc": "2025-12-31"
      }'
```

#### Ghi nhận thu phí bắt buộc
```bash
# tongPhi được tính tự động = soNguoi × dinhMuc × soThang
curl -X POST http://localhost:8080/api/thu-phi-ho-khau \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
        "hoKhauId": 1,
        "dotThuPhiId": 1,
        "ngayThu": "2025-01-15",
        "ghiChu": "Đã thanh toán đủ"
      }'
```

#### Ghi nhận thu phí tự nguyện
```bash
# tongPhi bắt buộc phải gửi trong request, giá trị > 0
curl -X POST http://localhost:8080/api/thu-phi-ho-khau \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
        "hoKhauId": 1,
        "dotThuPhiId": 2,
        "tongPhi": 500000,
        "ngayThu": "2025-01-20",
        "ghiChu": "Ủng hộ Tết"
      }'
```

## 🔑 Tài khoản mặc định
| Username  | Password | Role     | Mô tả                              |
|-----------|----------|----------|------------------------------------|
| admin     | admin123 | ADMIN    | Quản trị hệ thống (toàn quyền)     |
| totruong1 | admin123 | TOTRUONG | Tổ trưởng (quản lý hộ khẩu/nhân khẩu) |
| ketoan01  | admin123 | KETOAN   | Kế toán (quản lý thu phí)          |
| ketoan02  | admin123 | KETOAN   | Kế toán (quản lý thu phí)          |

## 🏗️ Cấu trúc dự án
```
backend/
├── src/
│   ├── main/java/com/example/quanlydancu/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/{request,response}/
│   │   ├── entity/
│   │   ├── exception/
│   │   ├── repository/
│   │   ├── security/
│   │   └── service/
│   └── resources/application.properties
├── test/java/com/example/quanlydancu/
├── test/ (shell scripts)
├── docs/
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

## 📊 Lược đồ cơ sở dữ liệu
- `tai_khoan`: tài khoản đăng nhập
- `ho_khau`: thông tin hộ khẩu
- `nhan_khau`: nhân khẩu thuộc hộ
- `dot_thu_phi`: đợt thu phí
- `thu_phi_ho_khau`: thông tin đóng góp của hộ
- `bien_dong`: lịch sử biến động nhân khẩu

## ✅ Quy tắc validation nổi bật
### `DotThuPhiRequestDto`
- `tenDot`, `loai`, `ngayBatDau`, `ngayKetThuc`, `dinhMuc`: bắt buộc, `dinhMuc > 0`

### `ThuPhiHoKhauRequestDto`
- `hoKhauId`, `dotThuPhiId`: bắt buộc, phải là số dương
- `ngayThu`: **bắt buộc cho cả BAT_BUOC và TU_NGUYEN**
- `tongPhi`: chỉ gửi khi đợt thu là `TU_NGUYEN` và giá trị phải > 0; **không được gửi** trường này với `BAT_BUOC`
- `ghiChu`: tùy chọn

## 🔢 Công thức tính phí
- `BAT_BUOC`: `tongPhi = soNguoi × dinhMuc × soThang`, trong đó `soThang` là số tháng giữa `ngayBatDau` và `ngayKetThuc` (tính cả hai đầu mút). Nếu thiếu ngày, hệ thống mặc định 1 tháng để tránh sai lệch lịch sử.
- `TU_NGUYEN`: `tongPhi` lấy trực tiếp từ trường `tongPhi` trong request, hệ thống không tự suy ra.
- Bảng `thu_phi_ho_khau` chỉ lưu trạng thái `DA_NOP`. `CHUA_NOP` chỉ xuất hiện ảo trong API tổng quan đối với hộ chưa có bản ghi.

## 🐛 Troubleshooting
- **Kết nối database lỗi:** kiểm tra PostgreSQL đang chạy, thông tin trong `application.properties`, DB `QuanLyDanCu` tồn tại
- **Port 8080 bận:** cập nhật `server.port=8081` hoặc dừng tiến trình `lsof -ti:8080 | xargs kill -9`
- **Swagger UI trắng:** bảo đảm `SecurityConfig` permit `/swagger-ui/**` và `/v3/api-docs/**`
- **Test thất bại:** xác nhận container Docker đang healthy (`docker compose ps`) và schema mới nhất đã được áp dụng

## 🔒 Phân quyền theo vai trò
| Vai trò   | Hộ khẩu / Nhân khẩu       | Đợt thu phí           | Thu phí hộ khẩu       |
|-----------|---------------------------|----------------------|----------------------|
| ADMIN     | Xem / Tạo / Sửa / Xóa     | Xem / Tạo / Sửa / Xóa | Xem / Tạo / Sửa / Xóa |
| TOTRUONG  | Xem / Tạo / Sửa / Xóa     | Xem                  | Xem                  |
| KETOAN    | Xem                       | Xem / Tạo / Sửa / Xóa | Xem / Tạo / Sửa / Xóa |

> **Lưu ý:** TOTRUONG chỉ quản lý hộ khẩu và nhân khẩu, không có quyền tạo/sửa/xóa đợt thu phí hay ghi nhận thu phí.
