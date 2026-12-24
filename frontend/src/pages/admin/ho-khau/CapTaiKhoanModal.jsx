import Icon from "../../../components/ui/Icon";
import Modal from "../../../components/ui/Modal";
import { useFeedback } from "../../../components/ui/feedbackContext";

/** Mật khẩu tạm chỉ được backend trả về một lần, đóng hộp thoại là không xem lại được. */
function CapTaiKhoanModal({ taiKhoan, onClose }) {
  const { notify } = useFeedback();

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(
        `Tên đăng nhập: ${taiKhoan.tenDangNhap}\nMật khẩu tạm: ${taiKhoan.matKhauTam}`
      );
      notify("Đã sao chép tên đăng nhập và mật khẩu tạm");
    } catch {
      // Trình duyệt chỉ cho sao chép trên localhost hoặc HTTPS
      notify("Trình duyệt không cho sao chép tự động, vui lòng chọn và chép tay", "error");
    }
  };

  return (
    <Modal title={`Tài khoản của hộ ${taiKhoan.tenDangNhap}`} variant="sm" onClose={onClose}>
      <div className="modal-body">
        <dl className="facts">
          <dt>Tên đăng nhập</dt>
          <dd>{taiKhoan.tenDangNhap}</dd>
          <dt>Mật khẩu tạm</dt>
          <dd>{taiKhoan.matKhauTam}</dd>
        </dl>
        <p className="account-note">
          Đưa hai thông tin này cho chủ hộ. Mật khẩu chỉ hiện một lần, và chủ hộ phải đổi khi đăng nhập lần đầu.
        </p>
      </div>
      <div className="modal-footer">
        <button type="button" className="btn btn-secondary" onClick={onClose}>
          Đóng
        </button>
        <button type="button" className="btn btn-primary" data-autofocus onClick={handleCopy}>
          <Icon name="copy" />
          Sao chép
        </button>
      </div>
    </Modal>
  );
}

export default CapTaiKhoanModal;
