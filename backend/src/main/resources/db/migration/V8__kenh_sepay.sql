ALTER TABLE giao_dich_thanh_toan DROP CONSTRAINT IF EXISTS giao_dich_thanh_toan_kenh_check;
ALTER TABLE giao_dich_thanh_toan
    ADD CONSTRAINT ck_giao_dich_kenh CHECK (kenh IN ('TIEN_MAT', 'VNPAY', 'SEPAY'));
