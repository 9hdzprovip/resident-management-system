import { taiTep } from "./taiTep";

/** Excel hộ khẩu và nhân khẩu; kế toán nhận số CCCD đã che */
export const xuatHoKhau = () => taiTep("/bao-cao/ho-khau");

/** Excel khoản đã chốt mà chưa nộp của mọi đợt */
export const xuatCongNo = () => taiTep("/bao-cao/cong-no");

/** Excel tiền đã nhận theo ngày nộp (ADMIN, KETOAN) */
export const xuatSoThu = (tuNgay, denNgay) => taiTep("/bao-cao/so-thu", { tuNgay, denNgay });

/** Biên lai PDF của khoản đã nộp (ADMIN, KETOAN) */
export const taiBienLai = (khoanId) => taiTep(`/thu-phi-ho-khau/${khoanId}/bien-lai`);
