import apiClient from "./apiClient";

/** Hộ gắn với tài khoản đang đăng nhập: {soHoKhau, tenChuHo, diaChi} */
export const getHoCuaToi = async () => {
  const response = await apiClient.get("/cu-dan/ho");
  return response.data;
};

/** Khoản đã phát hành của hộ, chưa nộp lên trước */
export const getKhoanThuCuaToi = async () => {
  const response = await apiClient.get("/cu-dan/khoan-thu");
  return response.data;
};

/** Tạo giao dịch VNPAY cho một khoản. Trả về {maGiaoDich, url} */
export const nopTien = async (khoanId) => {
  const response = await apiClient.post(`/cu-dan/khoan-thu/${khoanId}/thanh-toan`);
  return response.data;
};

export const kiemTraGiaoDichCuaToi = async (maGiaoDich) => {
  const response = await apiClient.post(`/cu-dan/giao-dich/${encodeURIComponent(maGiaoDich)}/kiem-tra`);
  return response.data;
};
