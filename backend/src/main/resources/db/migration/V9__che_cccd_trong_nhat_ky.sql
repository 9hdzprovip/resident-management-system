-- Nhật ký cũ ghi nguyên số CMND/CCCD khi sửa nhân khẩu. Chỉ giữ 3 số cuối, giống Cccd.che ở backend.
UPDATE bien_dong
SET noi_dung = regexp_replace(noi_dung, '\d(?=\d{3})', '*', 'g')
WHERE noi_dung LIKE 'Cập nhật CMND/CCCD:%';
