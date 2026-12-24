import { expect, test } from "vitest";
import { formatNgayIso, formatTien } from "./giaoDich";

test("formatNgayIso dùng ngày theo giờ máy", () => {
  expect(formatNgayIso(new Date(2026, 0, 5, 0, 30))).toBe("2026-01-05");
  expect(formatNgayIso(new Date(2026, 11, 31, 23, 59))).toBe("2026-12-31");
});

test("formatTien", () => {
  expect(formatTien(6000)).toBe("6.000 đ");
  expect(formatTien(null)).toBe("0 đ");
});
