import { describe, expect, it } from "vitest";
import { cacSoTrang, tongTrang } from "./phanTrang";

describe("tongTrang", () => {
  it("làm tròn lên và luôn có ít nhất một trang", () => {
    expect([0, 1, 20, 21, 40, 41].map((n) => tongTrang(n))).toEqual([1, 1, 1, 2, 2, 3]);
  });
});

describe("cacSoTrang", () => {
  it("ít trang thì hiện hết", () => {
    expect(cacSoTrang(2, 3)).toEqual([1, 2, 3]);
    expect(cacSoTrang(7, 7)).toEqual([1, 2, 3, 4, 5, 6, 7]);
  });

  it("nhiều trang thì bỏ bớt ở giữa, luôn có trang đầu, trang cuối và trang đang xem", () => {
    expect(cacSoTrang(1, 10)).toEqual([1, 2, 3, 4, 5, 0, 10]);
    expect(cacSoTrang(5, 10)).toEqual([1, 0, 4, 5, 6, 0, 10]);
    expect(cacSoTrang(10, 10)).toEqual([1, 0, 6, 7, 8, 9, 10]);
    for (let tong = 1; tong <= 30; tong++) {
      for (let trang = 1; trang <= tong; trang++) {
        const so = cacSoTrang(trang, tong).filter(Boolean);
        expect(so).toEqual([...new Set(so)].sort((a, b) => a - b));
        expect(so).toEqual(expect.arrayContaining([1, trang, tong]));
      }
    }
  });
});
