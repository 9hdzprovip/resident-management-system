import apiClient from "./apiClient";
import { taiTep } from "./taiTep";

/** Backend và nginx đều chỉ nhận file tới 1 MB */
export const TOI_DA_BYTE = 1024 * 1024;

const guiFile = async (duongDan, file) => {
  const data = new FormData();
  data.append("file", file);
  // Ghi đè application/json mặc định, nếu không axios đổi FormData thành JSON
  const response = await apiClient.post(duongDan, data, { headers: { "Content-Type": "multipart/form-data" } });
  return response.data;
};

export const taiFileMau = () => taiTep("/nhap-lieu/mau");

/** Đọc thử, không ghi gì: {soHoMoi, soNguoi, ho: [{soHoKhau, tenChuHo, diaChi, soNguoi, daCo}], loi: [{sheet, dong, cot, noiDung}]} */
export const kiemTraFileNhap = (file) => guiFile("/nhap-lieu/kiem-tra", file);

/** Nhập cả file; còn lỗi thì backend từ chối và không ghi dòng nào */
export const nhapFile = (file) => guiFile("/nhap-lieu", file);
