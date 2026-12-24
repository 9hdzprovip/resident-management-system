import { TRANG_THAI_GIAO_DICH } from "./giaoDich";

export const ROLE_LABELS = {
  ADMIN: "Quản trị viên",
  TOTRUONG: "Tổ trưởng",
  KETOAN: "Kế toán",
  CU_DAN: "Cư dân",
};

export const CHU_HO = "Chủ hộ";

/** Các quan hệ với chủ hộ mà giao diện cho chọn */
export const QUAN_HE = [CHU_HO, "Vợ/Chồng", "Con", "Bố/Mẹ", "Khác"];

export const RESIDENCY = {
  THUONG_TRU: { label: "Thường trú", icon: "home", tone: "blue" },
  TAM_TRU: { label: "Tạm trú", icon: "arrowIn", tone: "green" },
  TAM_VANG: { label: "Tạm vắng", icon: "arrowOut", tone: "yellow" },
  KHAI_TU: { label: "Khai tử", icon: "minus" },
};

export const residencyOf = (nhanKhau) => RESIDENCY[nhanKhau.trangThaiHienTai] ?? RESIDENCY.THUONG_TRU;

export const PAYMENT = {
  DA_NOP: { label: "Đã nộp", icon: "check", tone: "green" },
  NOP_THUA: { label: "Nộp thừa", icon: "alert", tone: "yellow" },
  CHUA_NOP: { label: "Chưa nộp", icon: "clock", tone: "yellow" },
  // Chỉ có ở giao diện: hộ chưa có khoản và không có ai phải tính phí trong đợt
  KHONG_PHAI_NOP: { label: "Không phải nộp", icon: "minus" },
};

export const paymentOf = (trangThai) => PAYMENT[trangThai] ?? { label: trangThai, icon: "minus" };

export const TRANSACTION = {
  CHO: { label: TRANG_THAI_GIAO_DICH.CHO, icon: "clock", tone: "yellow" },
  THANH_CONG: { label: TRANG_THAI_GIAO_DICH.THANH_CONG, icon: "check", tone: "green" },
  THAT_BAI: { label: TRANG_THAI_GIAO_DICH.THAT_BAI, icon: "close", tone: "red" },
  DA_HUY: { label: TRANG_THAI_GIAO_DICH.DA_HUY, icon: "minus" },
};

export const transactionOf = (trangThai) => TRANSACTION[trangThai] ?? { label: trangThai, icon: "minus" };

export const FEE_TYPE_LABELS = { BAT_BUOC: "Bắt buộc", TU_NGUYEN: "Tự nguyện" };

export const CHANGE_LABELS = {
  TAM_TRU: "Tạm trú",
  TAM_VANG: "Tạm vắng",
  KHAI_TU: "Khai tử",
  HUY_TAM_VANG: "Hủy tạm vắng",
  HUY_TAM_TRU: "Hủy tạm trú",
  THEM_MOI_THONG_TIN: "Thêm mới thông tin",
  THAY_DOI_THONG_TIN: "Thay đổi thông tin",
  CHUYEN_DEN: "Chuyển đến",
  CHUYEN_DI: "Chuyển đi",
  NHAP_HO: "Nhập hộ",
  TACH_HO: "Tách hộ",
};
