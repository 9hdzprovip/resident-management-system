import apiClient from "./apiClient";
import { taiTep } from "./taiTep";

/** Hộ gắn với tài khoản đang đăng nhập: {soHoKhau, tenChuHo, diaChi, email, coGuiEmail} */
export const getHoCuaToi = async () => {
  const response = await apiClient.get("/cu-dan/ho");
  return response.data;
};

/** Khoản đã phát hành của hộ, chưa nộp lên trước */
export const getKhoanThuCuaToi = async () => {
  const response = await apiClient.get("/cu-dan/khoan-thu");
  return response.data;
};

/**
 * Tạo giao dịch online cho một khoản. Mở trang trả tiền bằng moTrangThanhToan
 * Khoản đang có giao dịch chờ kết quả thì backend từ chối, trừ khi taoMoi = true
 */
export const nopTien = async (khoanId, taoMoi = false) => {
  const response = await apiClient.post(`/cu-dan/khoan-thu/${khoanId}/thanh-toan`, null, { params: { taoMoi } });
  return response.data;
};

export const kiemTraGiaoDichCuaToi = async (maGiaoDich) => {
  const response = await apiClient.post(`/cu-dan/giao-dich/${encodeURIComponent(maGiaoDich)}/kiem-tra`);
  return response.data;
};

/** Biên lai PDF của khoản hộ mình đã nộp */
export const taiBienLaiCuaToi = (khoanId) => taiTep(`/cu-dan/khoan-thu/${khoanId}/bien-lai`);

/** Email nhận biên lai và nhắc hạn; chuỗi rỗng là thôi nhận */
export const doiEmailCuaToi = (email) => apiClient.put("/cu-dan/email", { email });
