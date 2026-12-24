/** Phiên đăng nhập trong localStorage và các đường dẫn phụ thuộc vai trò. */

const KHOA = ["token", "username", "role", "phaiDoiMatKhau"];

/** Cổng thanh toán đưa mọi người dùng về đây (VNPAY_RETURN_URL), sau đó mới tách theo vai trò. */
export const KET_QUA_THANH_TOAN = "/thanh-toan/ket-qua";

export const luuPhien = ({ token, username, role, phaiDoiMatKhau }) => {
  localStorage.setItem("token", token);
  localStorage.setItem("username", username);
  localStorage.setItem("role", role);
  datPhaiDoiMatKhau(phaiDoiMatKhau);
};

export const xoaPhien = () => KHOA.forEach((khoa) => localStorage.removeItem(khoa));

export const phaiDoiMatKhau = () => localStorage.getItem("phaiDoiMatKhau") === "1";

export const datPhaiDoiMatKhau = (phaiDoi) =>
  phaiDoi ? localStorage.setItem("phaiDoiMatKhau", "1") : localStorage.removeItem("phaiDoiMatKhau");

export const trangChu = (role) => (role === "CU_DAN" ? "/cu-dan" : "/admin");

/** Trang đăng nhập, nhớ lại kết quả thanh toán đang xem dở để quay về sau khi đăng nhập. */
export const duongDanDangNhap = ({ pathname, search }) =>
  pathname.endsWith(KET_QUA_THANH_TOAN)
    ? `/login?tiep=${encodeURIComponent(KET_QUA_THANH_TOAN + search)}`
    : "/login";

/** Chỉ nhận `tiep` là trang kết quả, để link đăng nhập giả không đưa người dùng đi nơi khác. */
export const trangSauDangNhap = (search, role) => {
  const tiep = new URLSearchParams(search).get("tiep");
  return tiep?.startsWith(`${KET_QUA_THANH_TOAN}?`) ? tiep : trangChu(role);
};
