import { afterEach, describe, expect, it, vi } from "vitest";

vi.mock("./apiClient", () => ({ default: { get: vi.fn() } }));

import apiClient from "./apiClient";
import { apiErrorMessage } from "../utils/apiError";
import { taiTep, tenTep } from "./taiTep";

afterEach(() => vi.clearAllMocks());

describe("tenTep", () => {
  it("lấy tên file từ header", () => {
    expect(tenTep('attachment; filename="so-thu-2026-01-01.xlsx"')).toBe("so-thu-2026-01-01.xlsx");
  });

  it("có tên dự phòng khi thiếu header", () => {
    expect(tenTep(undefined)).toBe("tai-ve");
  });
});

describe("taiTep", () => {
  it("giữ được thông báo lỗi của backend dù phản hồi là Blob", async () => {
    const data = new Blob([JSON.stringify({ status: 422, message: "Khoản này chưa nộp" })]);
    apiClient.get.mockRejectedValue({ response: { status: 422, data } });
    const err = await taiTep("/x").catch((e) => e);
    expect(apiErrorMessage(err)).toBe("Khoản này chưa nộp");
  });

  it("lỗi không phải JSON thì dùng thông báo mặc định", async () => {
    apiClient.get.mockRejectedValue({ response: { status: 502, data: new Blob(["<html>"]) } });
    const err = await taiTep("/x").catch((e) => e);
    expect(apiErrorMessage(err, "Không tải được file")).toBe("Không tải được file");
  });
});
