import { describe, expect, it } from "vitest";
import { formatDate, formatDateTime, formatMoney, formatPercent, normalizeText } from "./format";

describe("format", () => {
  it("định dạng ngày và giờ từ API", () => {
    expect(formatDate("2025-01-09")).toBe("09/01/2025");
    expect(formatDateTime("2025-01-09T08:05:30.123")).toBe("09/01/2025 08:05");
    expect(formatDate(null)).toBe("-");
  });

  it("định dạng tiền và phần trăm, không lỗi khi thiếu dữ liệu", () => {
    expect(formatMoney(1234000)).toBe("1.234.000 đ");
    expect(formatMoney(undefined)).toBe("0 đ");
    expect(formatPercent(1, 3)).toBe("33,3%");
    expect(formatPercent(1, 0)).toBe("0%");
  });

  it("bỏ dấu tiếng Việt khi tìm kiếm", () => {
    expect(normalizeText(" Nguyễn Đức ")).toBe("nguyen duc");
  });
});
