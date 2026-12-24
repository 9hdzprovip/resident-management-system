import { useEffect, useState } from "react";
import { getDoiSoat, kiemTraGiaoDich } from "../../../api/thanhToanApi";
import { KENH, TRANG_THAI_GIAO_DICH, formatNgayIso, formatTien } from "../../../utils/giaoDich";
import "./DoiSoatPage.css";

const LY_DO = {
  NOP_THUA: "Nộp hai lần, cần hoàn lại một khoản",
  DA_HUY: "Khoản thu đã hủy nhưng vẫn nhận được tiền",
};

const dauThang = () => {
  const nay = new Date();
  return formatNgayIso(new Date(nay.getFullYear(), nay.getMonth(), 1));
};

function BangGiaoDich({ giaoDich, coLyDo, onKiemTra }) {
  return (
    <div className="table-container">
      <table className="data-table">
        <thead>
          <tr>
            <th>Thời gian</th>
            <th>Mã giao dịch</th>
            <th>Hộ khẩu</th>
            <th>Đợt thu</th>
            <th>Kênh</th>
            <th>Số tiền</th>
            <th>Trạng thái</th>
            <th>{coLyDo ? "Lý do" : "Người thực hiện"}</th>
          </tr>
        </thead>
        <tbody>
          {giaoDich.length === 0 ? (
            <tr>
              <td colSpan={8} className="empty-message">Không có giao dịch nào</td>
            </tr>
          ) : (
            giaoDich.map((g) => (
              <tr key={g.id}>
                <td>{new Date(g.ngayTao).toLocaleString("vi-VN")}</td>
                <td>{g.maGiaoDich}</td>
                <td>{g.soHoKhau} - {g.tenChuHo}</td>
                <td>{g.tenDot}</td>
                <td>{KENH[g.kenh] || g.kenh}</td>
                <td className="so-tien">{formatTien(g.soTien)}</td>
                <td>
                  <span className={`status-badge giao-dich-${g.trangThai}`}>
                    {TRANG_THAI_GIAO_DICH[g.trangThai] || g.trangThai}
                  </span>
                  {g.trangThai === "CHO" && onKiemTra && (
                    <button className="btn-refresh" onClick={() => onKiemTra(g.maGiaoDich)}>
                      Kiểm tra
                    </button>
                  )}
                </td>
                <td>{coLyDo ? LY_DO[g.trangThaiKhoan] : g.nguoiThucHien || "-"}</td>
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}

function DoiSoatPage() {
  const [tuNgay, setTuNgay] = useState(dauThang);
  const [denNgay, setDenNgay] = useState(() => formatNgayIso(new Date()));
  const [lanTai, setLanTai] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!tuNgay || !denNgay) return;
    let boQua = false; // đổi ngày nhanh thì chỉ lấy kết quả của lần cuối
    getDoiSoat(tuNgay, denNgay)
      .then((d) => {
        if (boQua) return;
        setData(d);
        setError("");
      })
      .catch((err) => {
        if (boQua) return;
        setData(null);
        setError(err.response?.data?.message || "Không thể tải dữ liệu đối soát");
      });
    return () => {
      boQua = true;
    };
  }, [tuNgay, denNgay, lanTai]);

  const taiLai = () => setLanTai((n) => n + 1);

  const handleKiemTra = async (maGiaoDich) => {
    try {
      const kq = await kiemTraGiaoDich(maGiaoDich);
      if (kq.trangThai === "CHO") alert("Giao dịch vẫn đang chờ kết quả");
      taiLai();
    } catch (err) {
      alert(err.response?.data?.message || "Không kiểm tra được giao dịch");
    }
  };

  return (
    <div className="doi-soat-page">
      <div className="page-header">
        <h1 className="page-title">Đối soát giao dịch</h1>
        <div className="header-actions">
          <button className="btn-refresh" onClick={taiLai}>🔄 Làm mới</button>
        </div>
      </div>

      <div className="filters-row">
        <div className="filter-group">
          <label htmlFor="tu-ngay">Từ ngày:</label>
          <input id="tu-ngay" type="date" value={tuNgay} onChange={(e) => setTuNgay(e.target.value)} />
        </div>
        <div className="filter-group">
          <label htmlFor="den-ngay">Đến ngày:</label>
          <input id="den-ngay" type="date" value={denNgay} onChange={(e) => setDenNgay(e.target.value)} />
        </div>
      </div>

      {error && <div className="error-message">{error}</div>}

      {data && (
        <>
          <div className="overview-cards">
            <div className="overview-card overview-success">
              <div className="overview-content">
                <div className="overview-label">Tiền mặt</div>
                <div className="overview-value">{formatTien(data.tongTienMat)}</div>
              </div>
            </div>
            <div className="overview-card overview-info">
              <div className="overview-content">
                <div className="overview-label">VNPAY</div>
                <div className="overview-value">{formatTien(data.tongVnpay)}</div>
              </div>
            </div>
            <div className="overview-card overview-warning">
              <div className="overview-content">
                <div className="overview-label">Giao dịch đang chờ</div>
                <div className="overview-value">{data.soGiaoDichCho}</div>
              </div>
            </div>
          </div>

          {data.canXuLy.length > 0 && (
            <>
              <h2>Cần xử lý</h2>
              <BangGiaoDich giaoDich={data.canXuLy} coLyDo />
            </>
          )}

          <h2>Tất cả giao dịch</h2>
          <BangGiaoDich giaoDich={data.giaoDich} onKiemTra={handleKiemTra} />
        </>
      )}
    </div>
  );
}

export default DoiSoatPage;
