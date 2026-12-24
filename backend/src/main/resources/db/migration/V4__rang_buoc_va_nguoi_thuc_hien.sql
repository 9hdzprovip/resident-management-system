-- Dừng ở đây nghĩa là có hộ bị ghi thu hai lần trong một đợt. Tìm bằng:
--   SELECT ho_khau_id, dot_thu_phi_id FROM thu_phi_ho_khau GROUP BY 1, 2 HAVING count(*) > 1;
CREATE UNIQUE INDEX uq_thu_phi_ho_dot ON thu_phi_ho_khau (ho_khau_id, dot_thu_phi_id);

ALTER TABLE bien_dong ADD COLUMN nguoi_thuc_hien VARCHAR(50);
CREATE INDEX ix_bien_dong_thoi_gian ON bien_dong (thoi_gian DESC, id DESC);
CREATE INDEX ix_nhan_khau_ho ON nhan_khau (ho_khau_id);
