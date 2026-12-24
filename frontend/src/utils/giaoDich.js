export const KENH = { TIEN_MAT: "Tiền mặt", VNPAY: "VNPAY", SEPAY: "SePay" };

export const TRANG_THAI_GIAO_DICH = {
  CHO: "Đang chờ",
  THANH_CONG: "Thành công",
  THAT_BAI: "Thất bại",
  DA_HUY: "Đã hủy",
};

export const formatTien = (soTien) => `${Number(soTien || 0).toLocaleString("vi-VN")} đ`;

/** Ngày theo giờ máy, dạng yyyy-MM-dd (toISOString trả ngày theo UTC, sai trước 7 giờ sáng) */
export const formatNgayIso = (d) =>
  [d.getFullYear(), d.getMonth() + 1, d.getDate()].map((n) => String(n).padStart(2, "0")).join("-");
