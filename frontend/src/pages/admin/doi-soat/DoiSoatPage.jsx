import { useEffect, useState } from "react";
import { xuatSoThu } from "../../../api/baoCaoApi";
import { getDoiSoat, kiemTraGiaoDich } from "../../../api/thanhToanApi";
import DataTable from "../../../components/ui/DataTable";
import DownloadButton from "../../../components/ui/DownloadButton";
import EmptyState from "../../../components/ui/EmptyState";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import Field from "../../../components/ui/Field";
import HouseholdNumber from "../../../components/ui/HouseholdNumber";
import Icon from "../../../components/ui/Icon";
import PageHeader from "../../../components/ui/PageHeader";
import StatusBadge from "../../../components/ui/StatusBadge";
import TableSkeleton from "../../../components/ui/TableSkeleton";
import { useFeedback } from "../../../components/ui/feedbackContext";
import { apiErrorMessage } from "../../../utils/apiError";
import { formatDateTime } from "../../../utils/format";
import { KENH, formatNgayIso, formatTien } from "../../../utils/giaoDich";
import { transactionOf } from "../../../utils/labels";
import "./DoiSoatPage.css";

const LY_DO = {
  NOP_THUA: "Nộp hai lần, cần hoàn lại một khoản",
  DA_HUY: "Khoản thu đã hủy nhưng vẫn nhận được tiền",
};

const dauThang = () => {
  const nay = new Date();
  return formatNgayIso(new Date(nay.getFullYear(), nay.getMonth(), 1));
};

function BangGiaoDich({ caption, giaoDich, coLyDo, onKiemTra }) {
  const columns = [
    { header: "Thời gian", className: "muted nowrap", cell: (g) => formatDateTime(g.ngayTao) },
    { header: "Hộ khẩu", cell: (g) => <HouseholdNumber number={g.soHoKhau} /> },
    { header: "Chủ hộ", className: "strong", cell: (g) => g.tenChuHo },
    { header: "Đợt thu", cell: (g) => g.tenDot },
    { header: "Kênh", className: "nowrap", cell: (g) => KENH[g.kenh] || g.kenh },
    { header: "Số tiền", className: "num nowrap", cell: (g) => formatTien(g.soTien) },
    {
      header: "Trạng thái",
      cell: (g) => (
        <div className="transaction-status">
          <StatusBadge status={transactionOf(g.trangThai)} />
          {g.trangThai === "CHO" && onKiemTra && (
            <button type="button" className="btn btn-quiet btn-sm" onClick={() => onKiemTra(g.maGiaoDich)}>
              Kiểm tra
            </button>
          )}
        </div>
      ),
    },
    coLyDo
      ? { header: "Lý do", cell: (g) => LY_DO[g.trangThaiKhoan] }
      : { header: "Người thực hiện", className: "muted", cell: (g) => g.nguoiThucHien || "-" },
    { header: "Mã giao dịch", className: "transaction-code", cell: (g) => g.maGiaoDich },
  ];

  return (
    <DataTable
      caption={caption}
      columns={columns}
      rows={giaoDich}
      rowKey={(g) => g.id}
      empty={
        <EmptyState icon="reconcile" title="Không có giao dịch nào">
          <p>Thử chọn khoảng ngày rộng hơn.</p>
        </EmptyState>
      }
    />
  );
}

function DoiSoatPage() {
  const { notify } = useFeedback();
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
        setError(apiErrorMessage(err, "Không thể tải dữ liệu đối soát"));
      });
    return () => {
      boQua = true;
    };
  }, [tuNgay, denNgay, lanTai]);

  const taiLai = () => setLanTai((n) => n + 1);

  const handleKiemTra = async (maGiaoDich) => {
    try {
      const kq = await kiemTraGiaoDich(maGiaoDich);
      notify(
        kq.trangThai === "CHO"
          ? "Giao dịch vẫn đang chờ kết quả"
          : `Kết quả giao dịch: ${transactionOf(kq.trangThai).label.toLowerCase()}`
      );
      taiLai();
    } catch (err) {
      notify(apiErrorMessage(err, "Không kiểm tra được giao dịch"), "error");
    }
  };

  return (
    <div className="page">
      <PageHeader title="Đối soát giao dịch">
        <button type="button" className="btn btn-secondary" onClick={taiLai}>
          <Icon name="refresh" />
          Làm mới
        </button>
        <DownloadButton onDownload={() => xuatSoThu(tuNgay, denNgay)} disabled={!tuNgay || !denNgay}>
          Xuất sổ thu
        </DownloadButton>
      </PageHeader>

      <div className="date-range">
        <Field label="Từ ngày">
          {(p) => <input {...p} type="date" value={tuNgay} onChange={(e) => setTuNgay(e.target.value)} />}
        </Field>
        <Field label="Đến ngày">
          {(p) => <input {...p} type="date" value={denNgay} onChange={(e) => setDenNgay(e.target.value)} />}
        </Field>
      </div>

      <ErrorAlert message={error} onRetry={taiLai} />
      {!data && !error && <TableSkeleton />}

      {data && (
        <>
          <dl className="received">
            <div>
              <dt>Tiền mặt</dt>
              <dd>{formatTien(data.tongTienMat)}</dd>
            </div>
            <div>
              <dt>Online</dt>
              <dd>{formatTien(data.tongOnline)}</dd>
            </div>
            <div>
              <dt>Giao dịch đang chờ</dt>
              <dd>{data.soGiaoDichCho}</dd>
            </div>
          </dl>

          {data.canXuLy.length > 0 && (
            <section>
              <h2 className="section-title">Cần xử lý</h2>
              <BangGiaoDich caption="Giao dịch cần xử lý" giaoDich={data.canXuLy} coLyDo />
            </section>
          )}

          <section>
            <h2 className="section-title">Tất cả giao dịch</h2>
            <BangGiaoDich caption="Tất cả giao dịch" giaoDich={data.giaoDich} onKiemTra={handleKiemTra} />
          </section>
        </>
      )}
    </div>
  );
}

export default DoiSoatPage;
