import apiClient from "./apiClient";

/** Tạo trang thanh toán online cho khoản bắt buộc của một hộ. Mở bằng moTrangThanhToan */
export const taoThanhToanOnline = async (hoKhauId, dotThuPhiId) => {
  const response = await apiClient.post("/thanh-toan/online", { hoKhauId, dotThuPhiId });
  return response.data;
};

/** Xem kết quả giao dịch, backend hỏi lại cổng thanh toán nếu còn chờ */
export const kiemTraGiaoDich = async (maGiaoDich) => {
  const response = await apiClient.post(`/thanh-toan/${encodeURIComponent(maGiaoDich)}/kiem-tra`);
  return response.data;
};

/** Giao dịch trong khoảng ngày (yyyy-MM-dd): {tongTienMat, tongOnline, soGiaoDichCho, canXuLy, giaoDich} */
export const getDoiSoat = async (tuNgay, denNgay) => {
  const response = await apiClient.get("/doi-soat", { params: { tuNgay, denNgay } });
  return response.data;
};
