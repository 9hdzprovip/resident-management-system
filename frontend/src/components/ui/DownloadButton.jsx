import { useState } from "react";
import { apiErrorMessage } from "../../utils/apiError";
import Icon from "./Icon";
import { useFeedback } from "./feedbackContext";

/** Nút tải file: khoá trong lúc chờ, lỗi hiện ở thông báo nổi. `onDownload` trả về promise. */
function DownloadButton({ onDownload, children, className = "btn btn-secondary", icon = true, disabled, ...props }) {
  const { notify } = useFeedback();
  const [busy, setBusy] = useState(false);

  const handleClick = async () => {
    setBusy(true);
    try {
      await onDownload();
    } catch (err) {
      notify(apiErrorMessage(err, "Không tải được file. Vui lòng thử lại."), "error");
    } finally {
      setBusy(false);
    }
  };

  return (
    <button {...props} type="button" className={className} onClick={handleClick} disabled={disabled || busy}>
      {icon && <Icon name="download" />}
      {busy ? "Đang tải..." : children}
    </button>
  );
}

export default DownloadButton;
