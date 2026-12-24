import { describe, expect, it } from "vitest";
import { duongDanDangNhap, trangChu, trangSauDangNhap } from "./phien";

const KET_QUA = "?vnp_TxnRef=1T99&vnp_OrderInfo=Thu+phi+khoan+1&vnp_ResponseCode=00";

describe("phien", () => {
  it("đưa mỗi vai trò về đúng khu vực", () => {
    expect(trangChu("CU_DAN")).toBe("/cu-dan");
    expect(trangChu("KETOAN")).toBe("/admin");
  });

  it.each(["/thanh-toan/ket-qua", "/admin/thanh-toan/ket-qua", "/cu-dan/thanh-toan/ket-qua"])(
    "hết phiên ở %s thì đăng nhập xong quay lại, giữ nguyên query string",
    (pathname) => {
      const login = new URL(duongDanDangNhap({ pathname, search: KET_QUA }), "http://x");
      expect(login.pathname).toBe("/login");
      expect(trangSauDangNhap(login.search, "CU_DAN")).toBe(`/thanh-toan/ket-qua${KET_QUA}`);
    }
  );

  it("trang khác thì về trang chủ", () => {
    expect(duongDanDangNhap({ pathname: "/admin/ho-khau", search: "" })).toBe("/login");
    expect(trangSauDangNhap("", "CU_DAN")).toBe("/cu-dan");
  });

  it.each(["https://lua-dao.vn", "//lua-dao.vn", "/thanh-toan/ket-qua.lua-dao.vn", "/admin/tai-khoan"])(
    "bỏ qua địa chỉ quay về lạ: %s",
    (tiep) => expect(trangSauDangNhap(`?tiep=${encodeURIComponent(tiep)}`, "ADMIN")).toBe("/admin")
  );
});
