# Design

Màu lấy từ mặt tiền nhà phố Việt Nam: men xanh của biển số nhà, tường vôi vàng, cửa chớp xanh lá, mái ngói. Giao diện sáng vì người dùng làm việc ban ngày, đối chiếu với giấy tờ.

## Số hộ khẩu

Số hộ khẩu là chữ đậm bình thường (`HouseholdNumber`), không đóng khung hay giả hình biển số nhà. Ở trang Thu phí, mỗi hộ là một ô nhỏ: nền xanh là đã nộp, nền trắng là chưa nộp, chỉ có viền là không phải nộp.

## Màu

Khai báo ở `frontend/src/index.css`.

| Token | Giá trị | Dùng cho |
|---|---|---|
| `--enamel` | `#164a9e` | Thanh bên, trang đăng nhập, nút chính, mục đang chọn, thanh dữ liệu |
| `--wall` | `#f0bb45` | Mảng tổng kết (Tổng quan, tiến độ thu, đối soát) |
| `--shutter` | `#1a7f55` | Trạng thái tốt: đã nộp, tạm trú, đang thu |
| `--brick` | `#b3341f` | Lỗi và thao tác xóa, khai tử |
| `--ground` / `--surface` | `#f3f6fb` / `#ffffff` | Nền trang / bảng và form |
| `--ink` / `--ink-muted` | `#15213a` / `#51607b` | Chữ chính / chữ phụ |

Chữ trên nền màu nhạt dùng `--wall-ink`, `--shutter-ink`, `--brick-deep`. Trạng thái luôn có biểu tượng và chữ, không chỉ dựa vào màu.

## Chữ

- **Barlow** 400/500/600 cho toàn bộ giao diện, tự host qua `@fontsource`, đủ dấu tiếng Việt.
- Số liệu dùng `tabular-nums`. Tiêu đề viết hoa chữ đầu câu, không viết hoa từng từ.

## Thành phần

- **Bảng:** `DataTable`. Từ 720px trở xuống, mỗi dòng tự xếp thành khối có nhãn cột. Tự chia 20 dòng một trang; danh sách có tìm kiếm hay bộ lọc thì truyền `resetKey` để về trang 1.
- **Hộp thoại:** `Modal` trên `<dialog>`. Form nằm giữa màn hình; hồ sơ nhân khẩu là ngăn kéo bên phải (`variant="drawer"`). Bấm ra ngoài chỉ đóng hộp thoại không có dữ liệu đang nhập.
- **Ô nhập:** `Field` lo nhãn, gợi ý, lỗi và thuộc tính trợ năng.
- **Phản hồi:** `useFeedback()` cho thông báo và hỏi lại. Lỗi của form hiện ngay trong form. Câu hỏi xóa phải nói rõ thứ gì sẽ mất.
- **Trạng thái:** `StatusBadge` là biểu tượng kèm chữ màu, không có nền, không bo viên thuốc.
- **Bo góc:** 4px cho nút và ô nhập, 6px cho khối lớn.
- **Biểu tượng:** `Icon`, nét 1.75, khung 24. Không dùng emoji.

## Chuyển động

Chỉ khi có thay đổi trạng thái: 150ms cho hover, 220ms cho hộp thoại. Tắt theo `prefers-reduced-motion`.
