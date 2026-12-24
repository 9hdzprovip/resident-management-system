import apiClient from "./apiClient";

/** Tạo URL thanh toán VNPAY cho khoản bắt buộc của một hộ. Trả về {maGiaoDich, url} */
export const taoThanhToanVnpay = async (hoKhauId, dotThuPhiId) => {
  const response = await apiClient.post("/thanh-toan/vnpay", { hoKhauId, dotThuPhiId });
  return response.data;
};

/** Xem kết quả giao dịch, backend hỏi lại VNPAY nếu còn chờ */
export const kiemTraGiaoDich = async (maGiaoDich) => {
  const response = await apiClient.post(`/thanh-toan/${encodeURIComponent(maGiaoDich)}/kiem-tra`);
  return response.data;
};

/** Giao dịch trong khoảng ngày (yyyy-MM-dd): {tongTienMat, tongVnpay, soGiaoDichCho, canXuLy, giaoDich} */
export const getDoiSoat = async (tuNgay, denNgay) => {
  const response = await apiClient.get("/doi-soat", { params: { tuNgay, denNgay } });
  return response.data;
};
