-- Ai đã được tính trong mỗi khoản bắt buộc. Người đổi hộ sau khi chốt sẽ không bị tính lần nữa trong cùng đợt.
CREATE TABLE thu_phi_nhan_khau (
    thu_phi_id BIGINT NOT NULL REFERENCES thu_phi_ho_khau(id) ON DELETE CASCADE,
    nhan_khau_id BIGINT NOT NULL REFERENCES nhan_khau(id),
    PRIMARY KEY (thu_phi_id, nhan_khau_id)
);
CREATE INDEX ix_thu_phi_nhan_khau_nguoi ON thu_phi_nhan_khau (nhan_khau_id);

-- Khoản cũ chỉ lưu số người. Chỉ điền khi số người hiện tại của hộ còn khớp, không khớp thì không đoán.
INSERT INTO thu_phi_nhan_khau (thu_phi_id, nhan_khau_id)
SELECT t.id, n.id
FROM thu_phi_ho_khau t
JOIN dot_thu_phi d ON d.id = t.dot_thu_phi_id AND d.loai = 'BAT_BUOC'
JOIN nhan_khau n ON n.ho_khau_id = t.ho_khau_id AND n.ngay_xoa IS NULL AND n.trang_thai IS DISTINCT FROM 'KHAI_TU'
WHERE t.trang_thai <> 'DA_HUY'
  AND t.so_nguoi = (SELECT count(*) FROM nhan_khau m
                    WHERE m.ho_khau_id = t.ho_khau_id AND m.ngay_xoa IS NULL AND m.trang_thai IS DISTINCT FROM 'KHAI_TU');
