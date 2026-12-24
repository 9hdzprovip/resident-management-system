import { useId, useLayoutEffect, useRef } from "react";
import Icon from "./Icon";

/**
 * Hộp thoại dựa trên <dialog>: trình duyệt lo giữ focus, phím Esc và trả focus khi đóng.
 *
 * @param variant         "sm" | "lg" | "drawer"
 * @param closeOnBackdrop chỉ bật cho hộp thoại không có dữ liệu đang nhập
 */
function Modal({ title, onClose, variant, closeOnBackdrop = false, children }) {
  const ref = useRef(null);
  const titleId = useId();

  useLayoutEffect(() => {
    const dialog = ref.current;
    dialog.showModal();
    dialog
      .querySelector(".modal-body :is(input, select, textarea):not(:disabled), .modal-footer [data-autofocus]")
      ?.focus();
    return () => dialog.close();
  }, []);

  return (
    <dialog
      ref={ref}
      className={`modal${variant ? ` modal-${variant}` : ""}`}
      aria-labelledby={titleId}
      onCancel={(e) => {
        e.preventDefault();
        onClose();
      }}
      // Trình duyệt có thể đóng thẳng khi nhấn Esc hai lần; bỏ qua sự kiện do chính component gây ra
      onClose={() => {
        if (ref.current && !ref.current.open) onClose();
      }}
      onMouseDown={(e) => {
        if (closeOnBackdrop && e.target === ref.current) onClose();
      }}
    >
      <div className="modal-header">
        <h2 id={titleId}>{title}</h2>
        <button type="button" className="icon-btn" onClick={onClose} aria-label="Đóng">
          <Icon name="close" size={20} />
        </button>
      </div>
      {children}
    </dialog>
  );
}

export default Modal;
