import { useState } from "react";
import { doiEmailCuaToi } from "../../api/cuDanApi";
import Field from "../../components/ui/Field";
import { useFeedback } from "../../components/ui/feedbackContext";
import { apiErrorMessage } from "../../utils/apiError";

/** Đăng ký email nhận biên lai và nhắc hạn. Để trống rồi lưu là thôi nhận. */
function EmailThongBao({ emailDaLuu }) {
  const { notify } = useFeedback();
  const [daLuu, setDaLuu] = useState(emailDaLuu ?? "");
  const [email, setEmail] = useState(daLuu);
  const [error, setError] = useState("");
  const [dangLuu, setDangLuu] = useState(false);
  const moi = email.trim();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setDangLuu(true);
    try {
      await doiEmailCuaToi(moi);
      setDaLuu(moi);
      setEmail(moi);
      notify(moi ? `Thông báo sẽ được gửi tới ${moi}` : "Đã thôi nhận thông báo qua email");
    } catch (err) {
      setError(apiErrorMessage(err, "Không lưu được. Vui lòng thử lại."));
    } finally {
      setDangLuu(false);
    }
  };

  return (
    <form className="resident-email" onSubmit={handleSubmit} noValidate>
      <h2 className="section-title">Nhận thông báo qua email</h2>
      <Field
        label="Email"
        error={error}
        hint={
          daLuu
            ? "Biên lai và lời nhắc trước hạn nộp được gửi tới đây. Xoá trống rồi lưu để thôi nhận."
            : "Nhận biên lai sau khi nộp và lời nhắc trước hạn nộp."
        }
      >
        {(p) => (
          <input {...p} type="email" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} />
        )}
      </Field>
      <button type="submit" className="btn btn-secondary" disabled={dangLuu || moi === daLuu}>
        {dangLuu ? "Đang lưu..." : "Lưu email"}
      </button>
    </form>
  );
}

export default EmailThongBao;
