import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { FeedbackContext } from "./feedbackContext";
import Icon from "./Icon";
import Modal from "./Modal";

const SUCCESS_MS = 4000;
const ERROR_MS = 9000;

/** Thay cho alert() và window.confirm(): thông báo nổi và hộp xác nhận. */
function FeedbackProvider({ children }) {
  const [toasts, setToasts] = useState([]);
  const [question, setQuestion] = useState(null);
  const nextId = useRef(0);
  const toastsRef = useRef(null);

  const dismiss = useCallback((id) => setToasts((prev) => prev.filter((t) => t.id !== id)), []);

  const notify = useCallback(
    (message, kind = "success") => {
      const id = nextId.current++;
      setToasts((prev) => [...prev, { id, message, kind }]);
      setTimeout(() => dismiss(id), kind === "error" ? ERROR_MS : SUCCESS_MS);
    },
    [dismiss]
  );

  const confirm = useCallback(
    (options) => new Promise((resolve) => setQuestion({ ...options, resolve })),
    []
  );

  const answer = (value) => {
    question.resolve(value);
    setQuestion(null);
  };

  // Mở lại popover để thông báo luôn nằm trên hộp thoại đang mở
  useEffect(() => {
    const el = toastsRef.current;
    if (el.matches(":popover-open")) el.hidePopover();
    el.showPopover();
  }, [toasts]);

  const value = useMemo(() => ({ notify, confirm }), [notify, confirm]);

  return (
    <FeedbackContext.Provider value={value}>
      {children}
      {question && (
        <Modal title={question.title} variant="sm" onClose={() => answer(false)}>
          <div className="modal-body">
            <p>{question.message}</p>
          </div>
          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" data-autofocus onClick={() => answer(false)}>
              {question.cancelLabel ?? "Giữ lại"}
            </button>
            <button type="button" className={`btn ${question.danger === false ? "btn-primary" : "btn-danger"}`} onClick={() => answer(true)}>
              {question.confirmLabel}
            </button>
          </div>
        </Modal>
      )}
      <div ref={toastsRef} className="toasts" popover="manual" role="status">
        {toasts.map((t) => (
          <div key={t.id} className={`toast toast-${t.kind}`}>
            <Icon name={t.kind === "error" ? "alert" : "check"} />
            <span>{t.message}</span>
            <button type="button" onClick={() => dismiss(t.id)} aria-label="Đóng thông báo">
              <Icon name="close" size={16} />
            </button>
          </div>
        ))}
      </div>
    </FeedbackContext.Provider>
  );
}

export default FeedbackProvider;
