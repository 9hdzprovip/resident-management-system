import apiClient from "./apiClient";

/**
 * Lấy danh sách hộ khẩu
 * GET /api/ho-khau
 */
export const getAllHoKhau = async () => {
  const response = await apiClient.get("/ho-khau");
  return response.data;
};

/**
 * Lấy chi tiết hộ khẩu (kèm danh sách nhân khẩu)
 * GET /api/ho-khau/{id}
 */
export const getHoKhauById = async (id) => {
  const response = await apiClient.get(`/ho-khau/${id}`);
  return response.data;
};

/**
 * Tạo hộ khẩu mới (ADMIN, TOTRUONG)
 * POST /api/ho-khau
 */
export const createHoKhau = async (data) => {
  const response = await apiClient.post("/ho-khau", data);
  return response.data;
};

/**
 * Cập nhật hộ khẩu (ADMIN, TOTRUONG)
 * PUT /api/ho-khau/{id}
 */
export const updateHoKhau = async (id, data) => {
  const response = await apiClient.put(`/ho-khau/${id}`, data);
  return response.data;
};

/**
 * Xóa hộ khẩu (ADMIN, TOTRUONG)
 * DELETE /api/ho-khau/{id}
 */
export const deleteHoKhau = async (id) => {
  const response = await apiClient.delete(`/ho-khau/${id}`);
  return response.data;
};

/**
 * Tách một số người ra lập hộ mới (ADMIN, TOTRUONG)
 * POST /api/ho-khau/{id}/tach
 * @param {Object} data - {soHoKhau, diaChi, thanhVien: [{nhanKhauId, quanHeChuHo}]}, trả về hộ mới
 */
export const tachHo = async (id, data) => {
  const response = await apiClient.post(`/ho-khau/${id}/tach`, data);
  return response.data;
};

/**
 * Nhập cả hộ vào hộ khác rồi đóng hộ này (ADMIN, TOTRUONG)
 * POST /api/ho-khau/{id}/nhap
 * @param {Object} data - {hoDichId, thanhVien: [{nhanKhauId, quanHeChuHo}]}, trả về hộ nhận
 */
export const nhapHo = async (id, data) => {
  const response = await apiClient.post(`/ho-khau/${id}/nhap`, data);
  return response.data;
};

/**
 * Cấp tài khoản cư dân cho hộ, hoặc cấp lại mật khẩu tạm nếu đã có (ADMIN)
 * POST /api/ho-khau/{id}/tai-khoan, trả về {tenDangNhap, matKhauTam}
 */
export const capTaiKhoanHo = async (id) => {
  const response = await apiClient.post(`/ho-khau/${id}/tai-khoan`);
  return response.data;
};
