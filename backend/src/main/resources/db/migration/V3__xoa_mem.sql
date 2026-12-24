-- Xoá hộ khẩu/nhân khẩu chỉ đánh dấu, để giữ nhật ký biến động và lịch sử nộp tiền.
ALTER TABLE ho_khau ADD COLUMN ngay_xoa TIMESTAMP;
ALTER TABLE nhan_khau ADD COLUMN ngay_xoa TIMESTAMP;

-- Số hộ khẩu và CCCD của bản ghi đã xoá được phép dùng lại.
ALTER TABLE ho_khau DROP CONSTRAINT IF EXISTS ho_khau_so_ho_khau_key;
CREATE UNIQUE INDEX uq_ho_khau_so ON ho_khau (so_ho_khau) WHERE ngay_xoa IS NULL;
DROP INDEX uq_nhan_khau_cccd;
CREATE UNIQUE INDEX uq_nhan_khau_cccd ON nhan_khau (cmnd_cccd) WHERE cmnd_cccd <> '' AND ngay_xoa IS NULL;

ALTER TABLE nhan_khau DROP CONSTRAINT fk_nhankhau_hokhau,
    ADD CONSTRAINT fk_nhankhau_hokhau FOREIGN KEY (ho_khau_id) REFERENCES ho_khau(id);
ALTER TABLE bien_dong DROP CONSTRAINT fk_biendong_hokhau, DROP CONSTRAINT fk_biendong_nhankhau,
    ADD CONSTRAINT fk_biendong_hokhau FOREIGN KEY (ho_khau_id) REFERENCES ho_khau(id),
    ADD CONSTRAINT fk_biendong_nhankhau FOREIGN KEY (nhan_khau_id) REFERENCES nhan_khau(id);
ALTER TABLE thu_phi_ho_khau DROP CONSTRAINT fk_thuphi_hokhau,
    ADD CONSTRAINT fk_thuphi_hokhau FOREIGN KEY (ho_khau_id) REFERENCES ho_khau(id);
