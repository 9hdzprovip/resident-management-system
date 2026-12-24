-- Tài khoản CU_DAN gắn với đúng một hộ, các vai trò cán bộ không gắn với hộ nào.
ALTER TABLE tai_khoan
    ADD COLUMN ho_khau_id BIGINT REFERENCES ho_khau(id),
    ADD COLUMN phai_doi_mat_khau BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT ck_tai_khoan_cu_dan
        CHECK ((vai_tro IS NOT DISTINCT FROM 'CU_DAN') = (ho_khau_id IS NOT NULL));
CREATE UNIQUE INDEX uq_tai_khoan_ho_khau ON tai_khoan (ho_khau_id);
