import { describe, expect, it } from "vitest";
import { calculateAge, validateCccd } from "./cccd";

const today = new Date("2026-06-15T10:00:00");
const nguoiLon = { ngaySinh: "2000-01-10", cmndCccd: "001200000001", ngayCap: "2020-01-01", noiCap: "CA Hà Nội" };

describe("calculateAge", () => {
  it("chưa tới sinh nhật thì chưa thêm tuổi", () => {
    expect(calculateAge("2012-06-16", today)).toBe(13);
    expect(calculateAge("2012-06-15", today)).toBe(14);
  });
  it("trả null khi ngày không hợp lệ", () => {
    expect(calculateAge("", today)).toBeNull();
    expect(calculateAge("abc", today)).toBeNull();
  });
});

describe("validateCccd", () => {
  it("chấp nhận người lớn đủ thông tin", () => {
    expect(validateCccd(nguoiLon, today)).toEqual({});
  });
  it("bắt buộc đủ ba trường từ 14 tuổi", () => {
    expect(Object.keys(validateCccd({ ngaySinh: "2000-01-10" }, today))).toEqual(["cmndCccd", "ngayCap", "noiCap"]);
  });
  it("dưới 14 tuổi phải để trống", () => {
    expect(validateCccd({ ngaySinh: "2020-01-01", cmndCccd: "" }, today)).toEqual({});
    expect(validateCccd({ ...nguoiLon, ngaySinh: "2020-01-01" }, today)).toHaveProperty("cmndCccd");
  });
  it("kiểm tra số CCCD và ngày cấp", () => {
    expect(validateCccd({ ...nguoiLon, cmndCccd: "123" }, today)).toHaveProperty("cmndCccd");
    expect(validateCccd({ ...nguoiLon, ngayCap: "2013-01-01" }, today)).toHaveProperty("ngayCap");
    expect(validateCccd({ ...nguoiLon, ngayCap: "2026-07-01" }, today)).toHaveProperty("ngayCap");
  });
});
