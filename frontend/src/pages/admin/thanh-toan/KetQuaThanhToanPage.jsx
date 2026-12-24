import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { kiemTraGiaoDich } from "../../../api/thanhToanApi";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import HouseholdNumber from "../../../components/ui/HouseholdNumber";
import Icon from "../../../components/ui/Icon";
import { apiErrorMessage } from "../../../utils/apiError";
import { formatTien } from "../../../utils/giaoDich";
import { transactionOf } from "../../../utils/labels";
import "./KetQuaThanhToanPage.css";

const SO_LAN_HOI = 10;
const CHO_MS = 3000;

const TIEU_DE = {
  CHO: "Đang chờ VNPAY xác nhận...",
  THANH_CONG: "Thanh toán thành công",
  THAT_BAI: "Thanh toán không thành công",
  DA_HUY: "Giao dịch đã bị hủy",
};

/**
 * VNPAY đưa trình duyệt về đây sau khi thanh toán. Tham số trên URL chỉ dùng để biết mã giao dịch,
 * kết quả luôn hỏi backend vì URL có thể bị sửa.
 */
function KetQuaThanhToanPage() {
  const [params] = useSearchParams();
  const maGiaoDich = params.get("vnp_TxnRef");
  const [giaoDich, setGiaoDich] = useState(null);
  const [error, setError] = useState(maGiaoDich ? "" : "Thiếu mã giao dịch");
  const [hetLuot, setHetLuot] = useState(false);

  useEffect(() => {
    if (!maGiaoDich) return;
    let dung = false;
    let timer;

    const hoi = async (lan) => {
      try {
        const data = await kiemTraGiaoDich(maGiaoDich);
        if (dung) return;
        setGiaoDich(data);
        if (data.trangThai !== "CHO") return;
        if (lan < SO_LAN_HOI) {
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
  }, [maGiaoDich]);

  const trangThai = giaoDich?.trangThai;

  return (
    <div className="payment-result">
      <div className={`payment-heading payment-${error ? "THAT_BAI" : trangThai || "CHO"}`} role="status">
        <Icon name={error ? "alert" : transactionOf(trangThai || "CHO").icon} size={28} />
        <h1>{error ? "Không có kết quả" : TIEU_DE[trangThai] || "Đang kiểm tra..."}</h1>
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
        {giaoDich?.trangThaiKhoan === "NOP_THUA" && (
          <ErrorAlert message="Khoản này đã được nộp trước đó nên bị nộp hai lần. Xem trang Đối soát để hoàn tiền." />
        )}
        {hetLuot && <p>Chưa có kết quả. Hệ thống sẽ tự kiểm tra lại, xem trạng thái ở trang Đối soát.</p>}
        <Link
          className="btn btn-primary"
          to={`/admin/thu-phi-ho-khau${giaoDich ? `?dot=${giaoDich.dotThuPhiId}` : ""}`}
        >
          Về trang thu phí
        </Link>
      </div>
    </div>
  );
}

export default KetQuaThanhToanPage;
