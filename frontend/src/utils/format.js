import { formatNgayIso, formatTien } from "./giaoDich";

/** Ngày kiểu yyyy-MM-dd hoặc yyyy-MM-ddTHH:mm:ss từ API → dd/MM/yyyy, không qua đổi múi giờ. */
export const formatDate = (value) => {
  if (!value) return "-";
  const [year, month, day] = value.slice(0, 10).split("-");
  return `${day}/${month}/${year}`;
};

export const formatTime = (value) => (value ? value.slice(11, 16) : "-");

export const formatDateTime = (value) => (value ? `${formatDate(value)} ${formatTime(value)}` : "-");

export const formatNumber = (value) => Number(value || 0).toLocaleString("vi-VN");

export const formatMoney = formatTien;

export const formatPercent = (value, total) =>
  `${(total ? (value / total) * 100 : 0).toLocaleString("vi-VN", { maximumFractionDigits: 1 })}%`;

/** Ngày hôm nay theo giờ máy, dạng yyyy-MM-dd để so sánh với ngày từ API. */
export const todayIso = () => formatNgayIso(new Date());

/** Bỏ dấu và chữ hoa để tìm kiếm: "Nguyễn" khớp "nguyen". */
export const normalizeText = (value) =>
  (value ?? "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[đĐ]/g, "d")
    .toLowerCase()
    .trim();
