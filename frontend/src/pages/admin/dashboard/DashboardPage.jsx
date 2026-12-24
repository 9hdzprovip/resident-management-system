import { useState, useEffect } from "react";
import { Link } from "react-router-dom";
import { getAllHoKhau } from "../../../api/hoKhauApi";
import { getAllNhanKhau, getGenderStats, getAgeStats } from "../../../api/nhanKhauApi";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import Icon from "../../../components/ui/Icon";
import PageHeader from "../../../components/ui/PageHeader";
import TableSkeleton from "../../../components/ui/TableSkeleton";
import { formatNumber, formatPercent } from "../../../utils/format";
import { RESIDENCY } from "../../../utils/labels";
import { apiErrorMessage } from "../../../utils/apiError";
import "./DashboardPage.css";

const AGE_GROUPS = [
  { key: "diHoc", label: "Đi học", note: "đến 16 tuổi" },
  { key: "diLam", label: "Đi làm", note: "17 đến 59 tuổi" },
  { key: "veHuu", label: "Về hưu", note: "từ 60 tuổi" },
];

/** Phân bố một nhóm người: thanh dài đúng tỉ lệ trên tổng, số liệu luôn ghi kèm. */
function Breakdown({ title, rows, total }) {
  return (
    <section className="breakdown">
      <h2 className="section-title">{title}</h2>
      <table>
        <thead className="visually-hidden">
          <tr>
            <th scope="col">Nhóm</th>
            <th scope="col">Số người</th>
            <th scope="col">Tỉ lệ</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.label}>
              <th scope="row">
                {row.label}
                {row.note && <small>{row.note}</small>}
                <span className="track" aria-hidden="true">
                  <span style={{ width: `${total ? (row.value / total) * 100 : 0}%` }} />
                </span>
              </th>
              <td className="value">{formatNumber(row.value)}</td>
              <td className="share">{formatPercent(row.value, total)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}

function DashboardPage() {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [stats, setStats] = useState(null);

  useEffect(() => {
    loadAllStats();
  }, []);

  const loadAllStats = async () => {
    try {
      setLoading(true);
      setError("");
      const [hoKhaus, nhanKhaus, genderStats, ageStats] = await Promise.all([
        getAllHoKhau(),
        getAllNhanKhau(),
        getGenderStats(),
        getAgeStats(),
      ]);
      setStats({ hoKhaus: hoKhaus || [], nhanKhaus: nhanKhaus || [], genderStats, ageStats });
    } catch (err) {
      console.error("Lỗi khi tải thống kê:", err);
      setError(apiErrorMessage(err, "Không thể tải thống kê"));
    } finally {
      setLoading(false);
    }
  };

  const renderStats = () => {
    const totalPeople = stats.nhanKhaus.length;

    const residencyRows = Object.entries(RESIDENCY).map(([key, { label }]) => ({
      label,
      value: stats.nhanKhaus.filter((nk) => (nk.trangThaiHienTai || "THUONG_TRU") === key).length,
    }));

    const genderRows = Object.entries({ Nam: 0, Nữ: 0, ...stats.genderStats?.byGender }).map(([label, value]) => ({
      label,
      value,
    }));

    const ageRows = AGE_GROUPS.map(({ key, label, note }) => ({
      label,
      note,
      value: stats.ageStats?.[key]?.soNguoi || 0,
    }));

    return (
      <div className="dashboard">
        <div className="totals">
          <Link to="/admin/ho-khau" className="total">
            <strong>{formatNumber(stats.hoKhaus.length)}</strong>
            <span>
              hộ khẩu
              <small>Mở danh sách hộ</small>
            </span>
          </Link>
          <Link to="/admin/nhan-khau" className="total">
            <strong>{formatNumber(totalPeople)}</strong>
            <span>
              nhân khẩu
              <small>Mở danh sách người</small>
            </span>
          </Link>
        </div>

        <div className="breakdowns">
          <Breakdown title="Độ tuổi" rows={ageRows} total={stats.ageStats?.total || totalPeople} />
          <Breakdown title="Giới tính" rows={genderRows} total={stats.genderStats?.total || totalPeople} />
          <Breakdown title="Tình trạng cư trú" rows={residencyRows} total={totalPeople} />
        </div>
      </div>
    );
  };

  return (
    <div className="page">
      <PageHeader title="Tổng quan">
        <button type="button" className="btn btn-secondary" onClick={loadAllStats} disabled={loading}>
          <Icon name="refresh" />
          Làm mới
        </button>
      </PageHeader>
      <ErrorAlert message={error} onRetry={loadAllStats} />
      {stats ? renderStats() : loading && <TableSkeleton rows={6} />}
    </div>
  );
}

export default DashboardPage;
