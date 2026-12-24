import { useState, useEffect } from "react";
import { getBienDong } from "../../../api/bienDongApi";
import DataTable from "../../../components/ui/DataTable";
import EmptyState from "../../../components/ui/EmptyState";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import HouseholdNumber from "../../../components/ui/HouseholdNumber";
import Icon from "../../../components/ui/Icon";
import PageHeader from "../../../components/ui/PageHeader";
import TableSkeleton from "../../../components/ui/TableSkeleton";
import { formatDate, formatNumber, formatTime } from "../../../utils/format";
import { CHANGE_LABELS } from "../../../utils/labels";
import { apiErrorMessage } from "../../../utils/apiError";
import "./BienDongPage.css";

function BienDongPage() {
  // Đổi trang hoặc bấm Làm mới đều tạo object mới nên effect chạy lại
  const [yeuCau, setYeuCau] = useState({ trang: 1 });
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let boQua = false; // bấm chuyển trang nhanh thì chỉ lấy kết quả của lần cuối
    getBienDong(yeuCau.trang)
      .then((kq) => {
        if (boQua) return;
        setData(kq);
        setError("");
      })
      .catch((err) => !boQua && setError(apiErrorMessage(err, "Không thể tải danh sách biến động")))
      .finally(() => !boQua && setLoading(false));
    return () => {
      boQua = true;
    };
  }, [yeuCau]);

  const tai = (trang) => {
    setLoading(true);
    setYeuCau({ trang });
  };
  const taiLai = () => tai(yeuCau.trang);

  const columns = [
    { header: "Giờ", className: "muted nowrap", cell: (bd) => formatTime(bd.thoiGian) },
    { header: "Loại biến động", className: "strong nowrap", cell: (bd) => CHANGE_LABELS[bd.loai] || bd.loai },
    { header: "Nội dung", className: "change-content", cell: (bd) => bd.noiDung || "-" },
    { header: "Hộ khẩu", cell: (bd) => <HouseholdNumber number={bd.soHoKhau} /> },
    { header: "Nhân khẩu", cell: (bd) => bd.tenNhanKhau || "-" },
    { header: "Người thực hiện", className: "muted", cell: (bd) => bd.nguoiThucHien || "-" },
  ];

  return (
    <div className="page">
      <PageHeader title="Biến động" meta={data && `${formatNumber(data.tongSo)} lần thay đổi được ghi lại`}>
        <button type="button" className="btn btn-secondary" onClick={taiLai} disabled={loading}>
          <Icon name="refresh" />
          Làm mới
        </button>
      </PageHeader>

      <ErrorAlert message={error} onRetry={taiLai} />

      {!data ? (
        loading && <TableSkeleton />
      ) : (
        <DataTable
          caption="Lịch sử thay đổi hộ khẩu và nhân khẩu"
          columns={columns}
          rows={data.duLieu}
          rowKey={(bd) => bd.id}
          groupOf={(bd) => formatDate(bd.thoiGian)}
          paging={{ page: data.trang, total: data.tongSo, disabled: loading, onChange: tai }}
          empty={
            <EmptyState icon="history" title="Chưa có biến động nào">
              <p>Mỗi lần thêm, sửa nhân khẩu hoặc đăng ký tạm trú, tạm vắng, khai tử sẽ được ghi lại tại đây.</p>
            </EmptyState>
          }
        />
      )}
    </div>
  );
}

export default BienDongPage;
