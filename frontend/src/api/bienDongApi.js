import { SO_DONG } from "../utils/phanTrang";
import apiClient from "./apiClient";

/**
 * Lấy một trang nhật ký biến động, mới nhất trước (chỉ đọc)
 * GET /api/bien-dong?trang=, trả về {duLieu, trang, kichThuoc, tongSo}
 */
export const getBienDong = async (trang) => {
  const response = await apiClient.get("/bien-dong", { params: { trang, kichThuoc: SO_DONG } });
  return response.data;
};

/**
 * Lấy chi tiết biến động
 * GET /api/bien-dong/{id}
 */
export const getBienDongById = async (id) => {
  const response = await apiClient.get(`/bien-dong/${id}`);
  return response.data;
};
