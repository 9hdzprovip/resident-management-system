/** Bộ biểu tượng nét 1.75, khung 24×24. Trang trí nên ẩn với trình đọc màn hình. */
const PATHS = {
  overview: "M4 20V10M10 20V4M16 20v-8M22 20H2",
  home: "M3 10.5 12 3l9 7.5M5 9v11h14V9M10 20v-6h4v6",
  users: "M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM2 21v-1a6 6 0 0 1 6-6h2a6 6 0 0 1 6 6v1M16 3.3a4 4 0 0 1 0 7.4M18.5 14.4A6 6 0 0 1 22 20v1",
  history: "M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5M12 7v5l3.5 2",
  calendar: "M4 5h16v16H4zM4 10h16M8 3v4M16 3v4",
  wallet: "M3 7v11a2 2 0 0 0 2 2h15V8H5a2 2 0 0 1 0-4h12v4M16.5 14h.01",
  account: "M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM5 21v-1a6 6 0 0 1 6-6h2a6 6 0 0 1 6 6v1",
  plus: "M12 5v14M5 12h14",
  refresh: "M20 11a8 8 0 0 0-14.3-4L3 9.5M3 4v5.5h5.5M4 13a8 8 0 0 0 14.3 4l2.7-2.5M21 20v-5.5h-5.5",
  search: "M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14ZM20.5 20.5 16 16",
  close: "M6 6l12 12M18 6 6 18",
  check: "M5 12.5l4.5 4.5L19 7.5",
  clock: "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18ZM12 7v5l3.5 2",
  alert: "M12 4 2.5 20h19L12 4ZM12 10v4.5M12 17.2v.01",
  arrowIn: "M14 4h5v16h-5M3 12h11M10 8l4 4-4 4",
  arrowOut: "M10 4H5v16h5M9 12h12M17 8l4 4-4 4",
  minus: "M6 12h12",
  next: "M9 5l7 7-7 7",
  eye: "M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12ZM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z",
  eyeOff: "M4 4l16 16M9.9 5.2A10 10 0 0 1 12 5c6.5 0 10 7 10 7a17 17 0 0 1-3 3.8M6.2 7.3A16.6 16.6 0 0 0 2 12s3.5 7 10 7a10 10 0 0 0 4.4-1M10 10a3 3 0 0 0 4 4",
  menu: "M4 7h16M4 12h16M4 17h16",
  logout: "M10 4H5v16h5M9 12h12M17 8l4 4-4 4",
  reconcile: "M9 11l3 3 8-9M20 12v8H4V4h11",
  download: "M12 4v11M7 10.5l5 5 5-5M4 20h16",
  upload: "M12 15V4M7 8.5l5-5 5 5M4 20h16",
  copy: "M9 9h11v12H9zM15 9V3H4v12h5",
  lock: "M5 11h14v10H5zM8 11V7a4 4 0 0 1 8 0v4",
};

function Icon({ name, size = 18 }) {
  return (
    <svg
      className="icon"
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d={PATHS[name]} />
    </svg>
  );
}

export default Icon;
