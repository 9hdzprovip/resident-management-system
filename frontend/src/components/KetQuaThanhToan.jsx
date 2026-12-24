import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import ErrorAlert from "./ui/ErrorAlert";
import HouseholdNumber from "./ui/HouseholdNumber";
import Icon from "./ui/Icon";
import { apiErrorMessage } from "../utils/apiError";
import { formatTien } from "../utils/giaoDich";
import { transactionOf } from "../utils/labels";
import "./KetQuaThanhToan.css";

const SO_LAN_HOI = 10;
const CHO_MS = 3000;

const TIEU_DE = {
  CHO: "Đang chờ xác nhận...",
  THANH_CONG: "Thanh toán thành công",
  THAT_BAI: "Thanh toán không thành công",
  DA_HUY: "Giao dịch đã bị hủy",
};

/**
 * Cổng thanh toán đưa trình duyệt về đây sau khi thanh toán. Tham số trên URL chỉ dùng để biết mã giao dịch,
 * kết quả luôn hỏi backend vì URL có thể bị sửa. Dùng chung cho cán bộ và cư dân.
 *
 * @param kiemTra hàm hỏi kết quả theo mã giao dịch, phải giữ nguyên giữa các lần render
 * @param duongVe hàm nhận giao dịch (hoặc null) và trả về đường dẫn của nút quay về
 */
function KetQuaThanhToan({ kiemTra, duongVe, nhanVe, loiNhanNopThua, loiNhanCho }) {
  const [params] = useSearchParams();
  const maGiaoDich = params.get("ma") ?? params.get("vnp_TxnRef");
  // SePay đưa về kèm dung=1 khi người dùng huỷ hoặc trang thanh toán lỗi: hỏi một lần, không chờ
  const soLanHoi = params.has("dung") ? 1 : SO_LAN_HOI;
  const [giaoDich, setGiaoDich] = useState(null);
  const [error, setError] = useState(maGiaoDich ? "" : "Thiếu mã giao dịch");
  const [hetLuot, setHetLuot] = useState(false);

  useEffect(() => {
    if (!maGiaoDich) return;
    let dung = false;
    let timer;

    const hoi = async (lan) => {
      try {
        const data = await kiemTra(maGiaoDich);
        if (dung) return;
        setGiaoDich(data);
        if (data.trangThai !== "CHO") return;
        if (lan < soLanHoi) {
          timer = setTimeout(() => hoi(lan + 1), CHO_MS);
        } else {
          setHetLuot(true);
        }
      } catch (err) {
        if (!dung) setError(apiErrorMessage(err, "Không kiểm tra được giao dịch"));
      }
    };
    hoi(1);

    return () => {
      dung = true;
      clearTimeout(timer);
    };
  }, [maGiaoDich, kiemTra, soLanHoi]);

  const trangThai = giaoDich?.trangThai;
  const chuaTra = hetLuot && params.has("dung");

  return (
    <div className="payment-result">
      <div className={`payment-heading payment-${error ? "THAT_BAI" : trangThai || "CHO"}`} role="status">
        <Icon name={error ? "alert" : transactionOf(trangThai || "CHO").icon} size={28} />
        <h1>{error ? "Không có kết quả" : (chuaTra ? "Bạn chưa hoàn tất thanh toán" : TIEU_DE[trangThai]) || "Đang kiểm tra..."}</h1>
      </div>
      <div className="payment-body">
        <ErrorAlert message={error} />
        {giaoDich && (
          <>
            <div className="payment-amount">
              <HouseholdNumber number={giaoDich.soHoKhau} large />
              <strong>{formatTien(giaoDich.soTien)}</strong>
            </div>
            <dl className="facts">
              <dt>Chủ hộ</dt>
              <dd>{giaoDich.tenChuHo}</dd>
              <dt>Đợt thu</dt>
              <dd>{giaoDich.tenDot}</dd>
              <dt>Mã giao dịch</dt>
              <dd>{giaoDich.maGiaoDich}</dd>
            </dl>
          </>
        )}
        {giaoDich?.trangThaiKhoan === "NOP_THUA" && <ErrorAlert message={loiNhanNopThua} />}
        {hetLuot && !chuaTra && <p>{loiNhanCho}</p>}
        <Link className="btn btn-primary" to={duongVe(giaoDich)}>
          {nhanVe}
        </Link>
      </div>
    </div>
  );
}

export default KetQuaThanhToan;
