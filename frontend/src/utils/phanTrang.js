export const SO_DONG = 20;

export const tongTrang = (tongSo, soDong = SO_DONG) => Math.max(1, Math.ceil(tongSo / soDong));

/** Các số trang cần hiện, 0 là chỗ bỏ bớt. Ví dụ trang 5 trên 10: [1, 0, 4, 5, 6, 0, 10] */
export const cacSoTrang = (trang, tong) => {
  if (tong <= 7) return Array.from({ length: tong }, (_, i) => i + 1);
  const dau = Math.max(2, Math.min(trang - 1, tong - 4));
  const cuoi = Math.min(tong - 1, Math.max(trang + 1, 5));
  const giua = Array.from({ length: cuoi - dau + 1 }, (_, i) => dau + i);
  return [1, ...(dau > 2 ? [0] : []), ...giua, ...(cuoi < tong - 1 ? [0] : []), tong];
};
