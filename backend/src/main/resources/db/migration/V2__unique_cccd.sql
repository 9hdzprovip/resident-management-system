-- Dừng ở đây nghĩa là DB đang có CCCD trùng. Tìm bằng:
--   SELECT cmnd_cccd, array_agg(id) FROM nhan_khau WHERE cmnd_cccd <> '' GROUP BY 1 HAVING count(*) > 1;
CREATE UNIQUE INDEX uq_nhan_khau_cccd ON nhan_khau (cmnd_cccd) WHERE cmnd_cccd <> '';
