import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { kiemTraGiaoDich } from "../../../api/thanhToanApi";
import { formatTien } from "../../../utils/giaoDich";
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
        if (!dung) setError(err.response?.data?.message || "Không kiểm tra được giao dịch");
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
    <div className="ket-qua-page">
      <h1 className={`ket-qua-${trangThai}`} role="status">
        {error ? "Không có kết quả" : TIEU_DE[trangThai] || "Đang kiểm tra..."}
      </h1>
      {error && <div className="error-message">{error}</div>}
      {giaoDich && (
        <dl>
          <dt>Hộ khẩu</dt>
          <dd>{giaoDich.soHoKhau} - {giaoDich.tenChuHo}</dd>
          <dt>Đợt thu</dt>
          <dd>{giaoDich.tenDot}</dd>
          <dt>Số tiền</dt>
          <dd>{formatTien(giaoDich.soTien)}</dd>
          <dt>Mã giao dịch</dt>
          <dd>{giaoDich.maGiaoDich}</dd>
        </dl>
      )}
      {giaoDich?.trangThaiKhoan === "NOP_THUA" && (
        <div className="error-message">
          Khoản này đã được nộp trước đó nên bị nộp hai lần. Xem trang Đối Soát để hoàn tiền.
        </div>
      )}
      {hetLuot && <p>Chưa có kết quả. Hệ thống sẽ tự kiểm tra lại, xem trạng thái ở trang Đối Soát.</p>}
      <Link to={`/admin/thu-phi-ho-khau${giaoDich ? `?dot=${giaoDich.dotThuPhiId}` : ""}`}>Về trang thu phí</Link>
    </div>
  );
}

export default KetQuaThanhToanPage;
