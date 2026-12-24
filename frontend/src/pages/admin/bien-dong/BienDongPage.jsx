import { useState, useEffect } from "react";
import { getAllBienDong } from "../../../api/bienDongApi";
import { getAllHoKhau } from "../../../api/hoKhauApi";
import { getAllNhanKhau } from "../../../api/nhanKhauApi";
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
  const [bienDongs, setBienDongs] = useState([]);
  const [hoKhaus, setHoKhaus] = useState([]);
  const [nhanKhaus, setNhanKhaus] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    loadAllData();
  }, []);

  const loadAllData = async () => {
    try {
      setLoading(true);
      setError("");
      const [bienDongData, hoKhauData, nhanKhauData] = await Promise.all([
        getAllBienDong(),
        getAllHoKhau(),
        getAllNhanKhau(),
      ]);
      setBienDongs(bienDongData || []);
      setHoKhaus(hoKhauData || []);
      setNhanKhaus(nhanKhauData || []);
    } catch (err) {
      setError(apiErrorMessage(err, "Không thể tải danh sách biến động"));
    } finally {
      setLoading(false);
    }
  };

  const getSoHoKhau = (hoKhauId) => hoKhaus.find((hk) => hk.id === hoKhauId)?.soHoKhau;
  const getTenNhanKhau = (nhanKhauId) => nhanKhaus.find((nk) => nk.id === nhanKhauId)?.hoTen || "-";

  const columns = [
    { header: "Giờ", className: "muted nowrap", cell: (bd) => formatTime(bd.thoiGian) },
    { header: "Loại biến động", className: "strong nowrap", cell: (bd) => CHANGE_LABELS[bd.loai] || bd.loai },
    { header: "Nội dung", className: "change-content", cell: (bd) => bd.noiDung || "-" },
    { header: "Hộ khẩu", cell: (bd) => <HouseholdNumber number={getSoHoKhau(bd.hoKhauId)} /> },
    { header: "Nhân khẩu", cell: (bd) => getTenNhanKhau(bd.nhanKhauId) },
    { header: "Người thực hiện", className: "muted", cell: (bd) => bd.nguoiThucHien || "-" },
  ];

  return (
    <div className="page">
      <PageHeader title="Biến động" meta={!loading && `${formatNumber(bienDongs.length)} lần thay đổi được ghi lại`}>
        <button type="button" className="btn btn-secondary" onClick={loadAllData} disabled={loading}>
          <Icon name="refresh" />
          Làm mới
        </button>
      </PageHeader>

      <ErrorAlert message={error} onRetry={loadAllData} />

      {loading ? (
        <TableSkeleton />
      ) : (
        !error && (
          <DataTable
            caption="Lịch sử thay đổi hộ khẩu và nhân khẩu"
            columns={columns}
            rows={bienDongs}
            rowKey={(bd) => bd.id}
            groupOf={(bd) => formatDate(bd.thoiGian)}
            empty={
              <EmptyState icon="history" title="Chưa có biến động nào">
                <p>Mỗi lần thêm, sửa nhân khẩu hoặc đăng ký tạm trú, tạm vắng, khai tử sẽ được ghi lại tại đây.</p>
              </EmptyState>
            }
          />
        )
      )}
    </div>
  );
}

export default BienDongPage;
