# Product

<!-- impeccable:product-schema 1 -->

> Nội dung được suy ra từ README.md, CLAUDE.md, docs/ROADMAP.md và mã nguồn. Mục ghi "(suy luận)" chưa được chủ dự án xác nhận.

## Platform

web

## Users

Cán bộ quản lý một tổ dân phố hoặc chung cư, đăng nhập bằng tài khoản do quản trị viên cấp:

- **Quản trị viên (ADMIN):** toàn quyền, quản lý tài khoản.
- **Tổ trưởng (TOTRUONG):** thêm, sửa hộ khẩu và nhân khẩu, đăng ký tạm trú, tạm vắng, khai tử. Chỉ xem phần thu phí.
- **Kế toán (KETOAN):** tạo đợt thu, ghi nhận khoản thu. Chỉ xem hộ khẩu và nhân khẩu.

Làm việc trên máy tính, ban ngày, thường xuyên đối chiếu với sổ sách và giấy tờ (suy luận). Tổ trưởng có thể tra cứu trên điện thoại khi đi từng hộ (suy luận).

## Product Purpose

Thay sổ giấy trong việc quản lý hộ khẩu, nhân khẩu, biến động cư trú và thu phí. Thành công là tra được một người hoặc một hộ trong vài giây, và biết ngay đợt thu nào còn hộ nào chưa nộp.

## Positioning

Nhân khẩu, biến động và phí nằm chung một hệ thống: số người thực tế trong hộ quyết định số phí phải nộp, và mỗi thay đổi đều được ghi nhật ký.

## Operating Context

- Tra cứu, nhập hồ sơ theo giấy tờ người dân mang tới.
- Mở đợt thu, thu từng hộ, theo dõi hộ còn thiếu.
- Xem lại lịch sử thay đổi khi có thắc mắc.

## Capabilities and Constraints

- Giao diện và thông báo lỗi bằng tiếng Việt, hiển thị thẳng thông báo của backend.
- Thuật ngữ cố định: hộ khẩu, nhân khẩu, biến động, đợt thu phí, định mức, thường trú, tạm trú, tạm vắng, khai tử.
- Phí bắt buộc = số người × định mức × số tháng. Phí tự nguyện do người nộp quyết định.
- Quyền kiểm tra ở cả backend và frontend.
- Chưa có phân trang ở API. Thanh toán online (VNPAY sandbox) đang được phát triển, chưa có giao diện.

## Brand Commitments

- Tên: SKYLINE MANAGER.
- Logo: `frontend/public/logo.jpg`, hình khối toà nhà màu chàm đậm `#262262` trên nền trắng.

## Evidence on Hand

- Ảnh khu chung cư `frontend/public/bg.jpg` (525×328).
- Không có số liệu sử dụng, đánh giá hay khách hàng. Không được bịa.

## Product Principles

1. Tra cứu nhanh hơn mở sổ.
2. Trạng thái (đã nộp, tạm vắng, khai tử) phải đọc được mà không cần dựa vào màu.
3. Thao tác khó hoàn tác phải nói rõ hậu quả trước khi thực hiện.
4. Người chỉ có quyền xem không thấy nút họ không dùng được.

## Accessibility & Inclusion

Chữ tiếng Việt có dấu phải hiển thị đúng ở mọi cỡ. Dùng được bằng bàn phím, tương phản đạt WCAG AA (suy luận).
