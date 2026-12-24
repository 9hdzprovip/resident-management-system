import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { getHoCuaToi, getKhoanThuCuaToi, kiemTraGiaoDichCuaToi, nopTien, taiBienLaiCuaToi } from "../../api/cuDanApi";
import DownloadButton from "../../components/ui/DownloadButton";
import EmptyState from "../../components/ui/EmptyState";
import ErrorAlert from "../../components/ui/ErrorAlert";
import HouseholdNumber from "../../components/ui/HouseholdNumber";
import Icon from "../../components/ui/Icon";
import StatusBadge from "../../components/ui/StatusBadge";
import TableSkeleton from "../../components/ui/TableSkeleton";
import { useFeedback } from "../../components/ui/feedbackContext";
import { apiErrorMessage } from "../../utils/apiError";
import { formatDate, formatMoney } from "../../utils/format";
import { paymentOf, transactionOf } from "../../utils/labels";
import { moTrangThanhToan } from "../../utils/moTrangThanhToan";
import { datPhaiDoiMatKhau } from "../../utils/phien";
import EmailThongBao from "./EmailThongBao";
import "./CuDanPage.css";

function CuDanPage() {
  const navigate = useNavigate();
  const { notify, confirm } = useFeedback();
  const [ho, setHo] = useState(null);
  const [khoanThu, setKhoanThu] = useState([]);
  const [error, setError] = useState("");
  const [dangNop, setDangNop] = useState(null);
  const [dangKiemTra, setDangKiemTra] = useState(null);
  const [lanTai, setLanTai] = useState(0);
  const taiLai = () => setLanTai((lan) => lan + 1);

  useEffect(() => {
    let dung = false;
    const tai = async () => {
      try {
        const [hoMoi, khoanMoi] = await Promise.all([getHoCuaToi(), getKhoanThuCuaToi()]);
        if (dung) return;
        setHo(hoMoi);
        setKhoanThu(khoanMoi);
        setError("");
      } catch (err) {
        if (dung) return;
        // Quản trị viên vừa cấp lại mật khẩu tạm trong lúc phiên này còn mở
        if (err.response?.status === 403) {
          datPhaiDoiMatKhau(true);
          navigate("/cu-dan/doi-mat-khau", { replace: true });
          return;
        }
        setError(apiErrorMessage(err, "Không tải được dữ liệu. Vui lòng kiểm tra kết nối mạng."));
      }
    };
    tai();
    return () => {
      dung = true;
    };
  }, [lanTai, navigate]);

  // Bấm Quay lại từ trang thanh toán: trình duyệt có thể dựng lại trang cũ với nút còn bị khoá
  useEffect(() => {
    const khiHienLai = (e) => {
      if (!e.persisted) return;
      setDangNop(null);
      taiLai();
    };
    window.addEventListener("pageshow", khiHienLai);
    return () => window.removeEventListener("pageshow", khiHienLai);
  }, []);

  const handleNop = async (khoan) => {
    const taoMoi = Boolean(khoan.maGiaoDichCho);
    if (taoMoi) {
      const accepted = await confirm({
        title: "Nộp lại khoản này?",
        message:
          "Lần nộp trước chưa có kết quả. Nếu tài khoản ngân hàng của bạn đã bị trừ tiền thì đừng nộp lại, vì sẽ bị trả hai lần.",
        confirmLabel: "Tôi chưa trả, nộp lại",
        cancelLabel: "Để tôi chờ",
        danger: false,
      });
      if (!accepted) return;
    }
    setDangNop(khoan.id);
    try {
      moTrangThanhToan(await nopTien(khoan.id, taoMoi));
    } catch (err) {
      notify(apiErrorMessage(err, "Không tạo được giao dịch. Vui lòng thử lại."), "error");
      setDangNop(null);
      taiLai();
    }
  };

  const handleKiemTra = async (khoan) => {
    setDangKiemTra(khoan.id);
    try {
      const { trangThai } = await kiemTraGiaoDichCuaToi(khoan.maGiaoDichCho);
      if (trangThai === "THANH_CONG") notify("Đã nhận được tiền");
      else if (trangThai === "CHO") notify("Chưa có kết quả. Vui lòng kiểm tra lại sau ít phút.");
      else notify("Lần nộp trước không thành công, bạn có thể nộp lại.", "error");
      taiLai();
    } catch (err) {
      notify(apiErrorMessage(err, "Không kiểm tra được. Vui lòng thử lại."), "error");
    } finally {
      setDangKiemTra(null);
    }
  };

  if (!ho) {
    return error ? <ErrorAlert message={error} onRetry={taiLai} /> : <TableSkeleton rows={5} />;
  }

  const chuaNop = khoanThu.filter((k) => k.trangThai === "CHUA_NOP" && k.soTien > 0);
  const daNop = khoanThu.filter((k) => k.trangThai !== "CHUA_NOP");
  const tongNo = chuaNop.reduce((tong, k) => tong + k.soTien, 0);

  return (
    <div className="page">
      <header className="resident-home">
        <h1>
          Hộ <HouseholdNumber number={ho.soHoKhau} />
        </h1>
        <p>{ho.tenChuHo}</p>
        <p>{ho.diaChi}</p>
      </header>

      <ErrorAlert message={error} onRetry={taiLai} />

      {khoanThu.length === 0 ? (
        <EmptyState icon="wallet" title="Chưa có khoản nào cần nộp">
          <p>Khi có đợt thu mới, khoản của hộ mình sẽ hiện ở đây.</p>
        </EmptyState>
      ) : chuaNop.length === 0 ? (
        <div className="resident-paid">
          <Icon name="check" size={26} />
          <strong>Hộ mình đã nộp đủ</strong>
        </div>
      ) : (
        <section className="resident-page-section">
          <div className="resident-due">
            <span>Còn phải nộp</span>
            <strong>{formatMoney(tongNo)}</strong>
          </div>
          <ul className="resident-bills">
            {chuaNop.map((k) => (
              <li key={k.id}>
                <div>
                  <h2>{k.tenDot}</h2>
                  <p>
                    {formatDate(k.ngayBatDau)} đến {formatDate(k.ngayKetThuc)}
                  </p>
                  <p>Tính cho {k.soNguoi} người</p>
                </div>
                <strong>{formatMoney(k.soTien)}</strong>
                {k.maGiaoDichCho && (
                  <div className="resident-pending">
                    <StatusBadge status={{ ...transactionOf("CHO"), label: "Đang chờ kết quả" }} />
                    <p>Nếu đã bị trừ tiền, bạn đừng nộp lại. Khoản này sẽ tự chuyển sang Đã nộp.</p>
                    <button
                      type="button"
                      className="btn btn-primary"
                      onClick={() => handleKiemTra(k)}
                      disabled={dangKiemTra !== null}
                      aria-label={`Kiểm tra lại ${k.tenDot}`}
                    >
                      {dangKiemTra === k.id ? "Đang kiểm tra..." : "Kiểm tra lại"}
                    </button>
                  </div>
                )}
                <button
                  type="button"
                  className={`btn ${k.maGiaoDichCho ? "btn-secondary" : "btn-primary"}`}
                  onClick={() => handleNop(k)}
                  disabled={dangNop !== null}
                  aria-label={`${k.maGiaoDichCho ? "Nộp lại" : "Nộp tiền"} ${k.tenDot}`}
                >
                  {dangNop === k.id ? "Đang mở trang thanh toán..." : k.maGiaoDichCho ? "Nộp lại" : "Nộp tiền"}
                </button>
              </li>
            ))}
          </ul>
        </section>
      )}

      {daNop.length > 0 && (
        <section>
          <h2 className="section-title">Đã nộp</h2>
          <ul className="resident-history">
            {daNop.map((k) => (
              <li key={k.id}>
                <span>{k.tenDot}</span>
                <strong>{formatMoney(k.soTien)}</strong>
                <span className="muted">Nộp ngày {formatDate(k.ngayNop)}</span>
                <StatusBadge status={paymentOf(k.trangThai)} />
                {k.trangThai === "NOP_THUA" && (
                  <p>Khoản này bị nộp hai lần. Vui lòng liên hệ kế toán để nhận lại phần thừa.</p>
                )}
                <DownloadButton
                  className="btn btn-quiet btn-sm"
                  onDownload={() => taiBienLaiCuaToi(k.id)}
                  aria-label={`Tải biên lai ${k.tenDot}`}
                >
                  Tải biên lai
                </DownloadButton>
              </li>
            ))}
          </ul>
        </section>
      )}

      {ho.coGuiEmail && <EmailThongBao emailDaLuu={ho.email} />}
    </div>
  );
}

export default CuDanPage;
