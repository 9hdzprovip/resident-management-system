import { useId } from "react";
import Icon from "./Icon";

/**
 * Nhãn, gợi ý và lỗi của một ô nhập. `children` là hàm nhận các thuộc tính cần gắn vào ô:
 * <Field label="Họ tên" required>{(p) => <input {...p} value={...} />}</Field>
 */
function Field({ label, required = false, error, hint, wide = false, children }) {
  const id = useId();
  const noteId = `${id}-note`;

  return (
    <div className={`field${wide ? " wide" : ""}`}>
      <label htmlFor={id}>
        {label}
        {required && (
          <span className="required" aria-hidden="true">
            {" "}
            *
          </span>
        )}
      </label>
      {children({
        id,
        className: "input",
        required,
        "aria-invalid": error ? true : undefined,
        "aria-describedby": error || hint ? noteId : undefined,
      })}
      {error ? (
        <p className="field-error" id={noteId}>
          <Icon name="alert" size={15} />
          {error}
        </p>
      ) : (
        hint && (
          <p className="field-hint" id={noteId}>
            {hint}
          </p>
        )
      )}
    </div>
  );
}

export default Field;
