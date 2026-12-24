import { describe, expect, it } from "vitest";
import { apiErrorMessage } from "./apiError";

describe("apiErrorMessage", () => {
  it("ưu tiên lỗi từng trường thay cho message chung", () => {
    const err = { response: { data: { message: "Validation failed", errors: { hoTen: "Thiếu họ tên", lyDo: "Thiếu lý do" } } } };
    expect(apiErrorMessage(err)).toBe("Thiếu họ tên. Thiếu lý do");
  });

  it("dùng message của backend, hoặc câu mặc định khi mất kết nối", () => {
    expect(apiErrorMessage({ response: { data: { message: "Trùng số hộ", errors: null } } })).toBe("Trùng số hộ");
    expect(apiErrorMessage(new Error("Network Error"), "Không thể tải")).toBe("Không thể tải");
  });
});
