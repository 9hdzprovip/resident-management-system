import { useState, useEffect } from "react";
import { Link } from "react-router-dom";
import { getAllDotThuPhi, createDotThuPhi, deleteDotThuPhi } from "../../../api/dotThuPhiApi";
import DataTable from "../../../components/ui/DataTable";
import EmptyState from "../../../components/ui/EmptyState";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import Field from "../../../components/ui/Field";
import Icon from "../../../components/ui/Icon";
import Modal from "../../../components/ui/Modal";
import PageHeader from "../../../components/ui/PageHeader";
import StatusBadge from "../../../components/ui/StatusBadge";
import TableSkeleton from "../../../components/ui/TableSkeleton";
import { useFeedback } from "../../../components/ui/feedbackContext";
import { formatDate, formatMoney, formatNumber, todayIso } from "../../../utils/format";
import { FEE_TYPE_LABELS } from "../../../utils/labels";
import { apiErrorMessage } from "../../../utils/apiError";

const EMPTY_FORM = { tenDot: "", loai: "BAT_BUOC", ngayBatDau: "", ngayKetThuc: "", dinhMuc: "" };

const periodStatus = ({ ngayBatDau, ngayKetThuc }) => {
  const today = todayIso();
  if (today < ngayBatDau) return { label: "Sắp tới", icon: "clock" };
  if (today > ngayKetThuc) return { label: "Đã kết thúc", icon: "minus" };
  return { label: "Đang thu", icon: "check", tone: "green" };
};

function DotThuPhiPage() {
  const { notify, confirm } = useFeedback();
  const [dotThuPhis, setDotThuPhis] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showModal, setShowModal] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState("");
  const [formData, setFormData] = useState(EMPTY_FORM);

  const role = localStorage.getItem("role");
  const isAdmin = role === "ADMIN";
  // Tổ trưởng chỉ được xem
  const canEdit = role === "ADMIN" || role === "KETOAN";

  useEffect(() => {
    loadDotThuPhis();
  }, []);

  const loadDotThuPhis = async () => {
    try {
      setLoading(true);
      setError("");
      const data = await getAllDotThuPhi();
      setDotThuPhis(data || []);
    } catch (err) {
      setError(apiErrorMessage(err, "Không thể tải danh sách đợt thu phí"));
    } finally {
      setLoading(false);
    }
  };

  const handleOpenModal = () => {
    setFormData(EMPTY_FORM);
    setSubmitError("");
    setShowModal(true);
  };

  const handleCloseModal = () => setShowModal(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (isSubmitting) return;
    setSubmitError("");

    if (formData.ngayKetThuc < formData.ngayBatDau) {
      setSubmitError("Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu");
      return;
    }

    // Định mức chỉ áp dụng cho đợt bắt buộc
    const dinhMuc = formData.loai === "BAT_BUOC" ? Number(formData.dinhMuc) : 0;
    if (formData.loai === "BAT_BUOC" && !(dinhMuc > 0)) {
      setSubmitError("Định mức phải lớn hơn 0");
      return;
    }

    try {
      setIsSubmitting(true);
      await createDotThuPhi({ ...formData, dinhMuc });
      notify("Đã tạo đợt thu phí");
      handleCloseModal();
      loadDotThuPhis();
    } catch (err) {
      setSubmitError(
        apiErrorMessage(err, "Có lỗi xảy ra khi tạo đợt thu phí")
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async (dot) => {
    const accepted = await confirm({
      title: "Xóa đợt thu phí?",
      message: `Đợt “${dot.tenDot}” sẽ bị xóa hẳn và không khôi phục được. Đợt đã có hộ nộp tiền thì không xóa được.`,
      confirmLabel: "Xóa đợt thu",
    });
    if (!accepted) return;
    try {
      await deleteDotThuPhi(dot.id);
      notify("Đã xóa đợt thu phí");
      loadDotThuPhis();
    } catch (err) {
      notify(apiErrorMessage(err, "Không thể xóa đợt thu phí"), "error");
    }
  };

  const bind = (name) => ({
    value: formData[name],
    onChange: (e) => setFormData({ ...formData, [name]: e.target.value }),
  });

  const columns = [
    { header: "STT", className: "index", cell: (_, index) => index + 1 },
    { header: "Tên đợt", className: "strong", cell: (dot) => dot.tenDot || "-" },
    { header: "Loại", cell: (dot) => FEE_TYPE_LABELS[dot.loai] },
    {
      header: "Thời gian",
      className: "nowrap",
      cell: (dot) => `${formatDate(dot.ngayBatDau)} – ${formatDate(dot.ngayKetThuc)}`,
    },
    { header: "Tình trạng", cell: (dot) => <StatusBadge status={periodStatus(dot)} /> },
    {
      header: "Định mức (người/tháng)",
      className: "num nowrap",
      cell: (dot) => (dot.loai === "BAT_BUOC" || dot.dinhMuc > 0 ? formatMoney(dot.dinhMuc) : "-"),
    },
    {
      header: "Thao tác",
      className: "actions",
      cell: (dot) => (
        <div className="row-actions">
          <Link className="btn btn-quiet btn-sm" to={`/admin/thu-phi-ho-khau?dot=${dot.id}`}>
            Xem khoản thu
          </Link>
          {isAdmin && (
            <button type="button" className="btn btn-danger-quiet btn-sm" onClick={() => handleDelete(dot)}>
              Xóa
            </button>
          )}
        </div>
      ),
    },
  ];

  const firstLoad = loading && dotThuPhis.length === 0;
  const activeCount = dotThuPhis.filter((dot) => periodStatus(dot).label === "Đang thu").length;

  return (
    <div className="page">
      <PageHeader
        title="Đợt thu phí"
        meta={!firstLoad && `${formatNumber(dotThuPhis.length)} đợt, ${formatNumber(activeCount)} đợt đang thu`}
      >
        <button type="button" className="btn btn-secondary" onClick={loadDotThuPhis} disabled={loading}>
          <Icon name="refresh" />
          Làm mới
        </button>
        {canEdit && (
          <button type="button" className="btn btn-primary" onClick={handleOpenModal}>
            <Icon name="plus" />
            Thêm đợt thu phí
          </button>
        )}
      </PageHeader>

      <ErrorAlert message={error} onRetry={loadDotThuPhis} />

      {firstLoad ? (
        <TableSkeleton rows={5} />
      ) : (
        !(error && dotThuPhis.length === 0) && (
          <DataTable
            caption="Danh sách đợt thu phí"
            columns={columns}
            rows={dotThuPhis}
            rowKey={(dot) => dot.id}
            empty={
              <EmptyState icon="calendar" title="Chưa có đợt thu phí nào">
                <p>Mỗi đợt có thời gian thu và định mức riêng. Tạo đợt xong thì ghi nhận tiền ở trang Thu phí hộ khẩu.</p>
              </EmptyState>
            }
          />
        )
      )}

      {canEdit && showModal && (
        <Modal title="Thêm đợt thu phí" onClose={handleCloseModal}>
          <form onSubmit={handleSubmit}>
            <div className="modal-body">
              <div className="form-grid">
                <Field label="Tên đợt" required wide>
                  {(p) => <input {...p} type="text" placeholder="Phí vệ sinh tháng 1/2027" {...bind("tenDot")} />}
                </Field>
                <Field
                  label="Loại phí"
                  required
                  wide
                  hint={
                    formData.loai === "BAT_BUOC"
                      ? "Mỗi hộ nộp theo số người × định mức × số tháng"
                      : "Không có định mức, mỗi hộ tự chọn số tiền khi nộp"
                  }
                >
                  {(p) => (
                    <select {...p} {...bind("loai")}>
                      <option value="BAT_BUOC">Bắt buộc</option>
                      <option value="TU_NGUYEN">Tự nguyện</option>
                    </select>
                  )}
                </Field>
                <Field label="Ngày bắt đầu" required>
                  {(p) => <input {...p} type="date" {...bind("ngayBatDau")} />}
                </Field>
                <Field label="Ngày kết thúc" required>
                  {(p) => <input {...p} type="date" min={formData.ngayBatDau || undefined} {...bind("ngayKetThuc")} />}
                </Field>
                {formData.loai === "BAT_BUOC" && (
                  <Field label="Định mức (đồng/người/tháng)" required wide>
                    {(p) => <input {...p} type="number" inputMode="numeric" min="1" step="any" {...bind("dinhMuc")} />}
                  </Field>
                )}
              </div>
            </div>
            <ErrorAlert message={submitError} />
            <div className="modal-footer">
              <button type="button" className="btn btn-secondary" onClick={handleCloseModal}>
                Hủy
              </button>
              <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
                {isSubmitting ? "Đang lưu..." : "Tạo đợt thu"}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}

export default DotThuPhiPage;
