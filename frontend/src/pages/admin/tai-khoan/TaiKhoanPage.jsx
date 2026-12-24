import { useState, useEffect } from "react";
import { getAllTaiKhoan, createTaiKhoan, deleteTaiKhoan } from "../../../api/taiKhoanApi";
import DataTable from "../../../components/ui/DataTable";
import EmptyState from "../../../components/ui/EmptyState";
import ErrorAlert from "../../../components/ui/ErrorAlert";
import Field from "../../../components/ui/Field";
import Icon from "../../../components/ui/Icon";
import Modal from "../../../components/ui/Modal";
import PageHeader from "../../../components/ui/PageHeader";
import TableSkeleton from "../../../components/ui/TableSkeleton";
import { useFeedback } from "../../../components/ui/feedbackContext";
import { formatDateTime, formatNumber } from "../../../utils/format";
import { ROLE_LABELS } from "../../../utils/labels";
import { apiErrorMessage } from "../../../utils/apiError";

const EMPTY_FORM = { username: "", password: "", role: "TOTRUONG", hoTen: "", email: "", soDienThoai: "" };

const validateForm = ({ email, soDienThoai }) => {
  const errors = {};
  if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    errors.email = "Email không hợp lệ";
  }
  if (soDienThoai && !/^\d{10,11}$/.test(soDienThoai)) {
    errors.soDienThoai = "Số điện thoại phải từ 10 đến 11 số";
  }
  return errors;
};

function TaiKhoanPage() {
  const { notify, confirm } = useFeedback();
  const [accounts, setAccounts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showModal, setShowModal] = useState(false);
  const [formData, setFormData] = useState(EMPTY_FORM);
  const [validationErrors, setValidationErrors] = useState({});
  const [submitError, setSubmitError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const currentUsername = localStorage.getItem("username");

  useEffect(() => {
    loadAccounts();
  }, []);

  const loadAccounts = async () => {
    try {
      setLoading(true);
      setError("");
      const data = await getAllTaiKhoan();
      setAccounts(data || []);
    } catch (err) {
      setError(apiErrorMessage(err, "Không thể tải danh sách tài khoản"));
    } finally {
      setLoading(false);
    }
  };

  const handleOpenModal = () => {
    setFormData(EMPTY_FORM);
    setValidationErrors({});
    setSubmitError("");
    setShowModal(true);
  };

  const handleCloseModal = () => setShowModal(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const errors = validateForm(formData);
    setValidationErrors(errors);
    setSubmitError("");
    if (Object.keys(errors).length > 0) return;

    try {
      setIsSubmitting(true);
      await createTaiKhoan(
        formData.username,
        formData.password,
        formData.role,
        formData.hoTen,
        formData.email,
        formData.soDienThoai
      );
      notify(`Đã tạo tài khoản ${formData.username}`);
      handleCloseModal();
      loadAccounts();
    } catch (err) {
      setSubmitError(apiErrorMessage(err));
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async (acc) => {
    const accepted = await confirm({
      title: `Xóa tài khoản ${acc.tenDangNhap}?`,
      message: "Người dùng này sẽ không đăng nhập được nữa. Không thể khôi phục tài khoản đã xóa.",
      confirmLabel: "Xóa tài khoản",
    });
    if (!accepted) return;
    try {
      await deleteTaiKhoan(acc.id);
      notify("Đã xóa tài khoản");
      loadAccounts();
    } catch (err) {
      notify(apiErrorMessage(err), "error");
    }
  };

  const bind = (name) => ({
    value: formData[name],
    onChange: (e) => setFormData({ ...formData, [name]: e.target.value }),
  });

  const columns = [
    { header: "STT", className: "index", cell: (_, index) => index + 1 },
    {
      header: "Tên đăng nhập",
      className: "strong",
      cell: (acc) => (
        <span>
          {acc.tenDangNhap}
          {acc.tenDangNhap === currentUsername && <span className="muted"> (bạn)</span>}
        </span>
      ),
    },
    { header: "Vai trò", cell: (acc) => ROLE_LABELS[acc.vaiTro] || acc.vaiTro },
    { header: "Họ tên", cell: (acc) => acc.hoTen || "-" },
    { header: "Email", cell: (acc) => acc.email || "-" },
    { header: "Ngày tạo", className: "muted nowrap", cell: (acc) => formatDateTime(acc.ngayTao) },
    {
      header: "Thao tác",
      className: "actions",
      // Backend không cho xoá chính mình và tài khoản quản trị viên
      cell: (acc) =>
        acc.tenDangNhap !== currentUsername &&
        acc.vaiTro !== "ADMIN" && (
          <div className="row-actions">
            <button type="button" className="btn btn-danger-quiet btn-sm" onClick={() => handleDelete(acc)}>
              Xóa
            </button>
          </div>
        ),
    },
  ];

  const firstLoad = loading && accounts.length === 0;

  return (
    <div className="page">
      <PageHeader title="Tài khoản" meta={!firstLoad && `${formatNumber(accounts.length)} tài khoản đăng nhập`}>
        <button type="button" className="btn btn-secondary" onClick={loadAccounts} disabled={loading}>
          <Icon name="refresh" />
          Làm mới
        </button>
        <button type="button" className="btn btn-primary" onClick={handleOpenModal}>
          <Icon name="plus" />
          Thêm tài khoản
        </button>
      </PageHeader>

      <ErrorAlert message={error} onRetry={loadAccounts} />

      {firstLoad ? (
        <TableSkeleton rows={4} />
      ) : (
        !(error && accounts.length === 0) && (
          <DataTable
            caption="Danh sách tài khoản"
            columns={columns}
            rows={accounts}
            rowKey={(acc) => acc.id}
            empty={<EmptyState icon="account" title="Chưa có tài khoản nào" />}
          />
        )
      )}

      {showModal && (
        <Modal title="Thêm tài khoản" onClose={handleCloseModal}>
          <form onSubmit={handleSubmit}>
            <div className="modal-body">
              <div className="form-grid">
                <Field label="Tên đăng nhập" required hint="Ít nhất 3 ký tự">
                  {(p) => <input {...p} type="text" autoComplete="off" minLength={3} {...bind("username")} />}
                </Field>
                <Field label="Mật khẩu" required hint="Ít nhất 6 ký tự">
                  {(p) => (
                    <input {...p} type="password" autoComplete="new-password" minLength={6} {...bind("password")} />
                  )}
                </Field>
                <Field
                  label="Vai trò"
                  required
                  wide
                  hint={
                    formData.role === "TOTRUONG"
                      ? "Sửa được hộ khẩu, nhân khẩu; chỉ xem thu phí"
                      : "Sửa được thu phí; chỉ xem hộ khẩu, nhân khẩu"
                  }
                >
                  {(p) => (
                    <select {...p} {...bind("role")}>
                      <option value="TOTRUONG">Tổ trưởng</option>
                      <option value="KETOAN">Kế toán</option>
                    </select>
                  )}
                </Field>
                <Field label="Họ tên" wide>
                  {(p) => <input {...p} type="text" {...bind("hoTen")} />}
                </Field>
                <Field label="Email" error={validationErrors.email}>
                  {(p) => <input {...p} type="email" {...bind("email")} />}
                </Field>
                <Field label="Số điện thoại" error={validationErrors.soDienThoai} hint="10 đến 11 số">
                  {(p) => <input {...p} type="tel" {...bind("soDienThoai")} />}
                </Field>
              </div>
            </div>
            <ErrorAlert message={submitError} />
            <div className="modal-footer">
              <button type="button" className="btn btn-secondary" onClick={handleCloseModal}>
                Hủy
              </button>
              <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
                {isSubmitting ? "Đang lưu..." : "Tạo tài khoản"}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  );
}

export default TaiKhoanPage;
