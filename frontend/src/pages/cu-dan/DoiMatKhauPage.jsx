import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { doiMatKhauApi } from "../../api/authApi";
import ErrorAlert from "../../components/ui/ErrorAlert";
import Field from "../../components/ui/Field";
import { useFeedback } from "../../components/ui/feedbackContext";
import { apiErrorMessage } from "../../utils/apiError";
import { datPhaiDoiMatKhau, phaiDoiMatKhau } from "../../utils/phien";
import "./DoiMatKhauPage.css";

function DoiMatKhauPage() {
  const navigate = useNavigate();
  const { notify } = useFeedback();
  const [batBuoc] = useState(phaiDoiMatKhau);
  const [form, setForm] = useState({ cu: "", moi: "", nhapLai: "" });
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState("");
  const [dangLuu, setDangLuu] = useState(false);

  const bind = (name) => ({
    type: "password",
    value: form[name],
    onChange: (e) => setForm({ ...form, [name]: e.target.value }),
  });

  const handleSubmit = async (e) => {
    e.preventDefault();
    const loi = {};
    if (!form.cu) loi.cu = "Vui lòng nhập mật khẩu đang dùng";
    if (form.moi.length < 6) loi.moi = "Mật khẩu mới phải có ít nhất 6 ký tự";
    if (form.nhapLai !== form.moi) loi.nhapLai = "Hai lần nhập không giống nhau";
    setErrors(loi);
    setSubmitError("");
    if (Object.keys(loi).length > 0) return;

    setDangLuu(true);
    try {
      await doiMatKhauApi(form.cu, form.moi);
      datPhaiDoiMatKhau(false);
      notify("Đã đổi mật khẩu");
      navigate("/cu-dan", { replace: true });
    } catch (err) {
      setSubmitError(apiErrorMessage(err, "Không đổi được mật khẩu. Vui lòng thử lại."));
      setDangLuu(false);
    }
  };

  return (
    <form className="change-password" onSubmit={handleSubmit} noValidate>
      <div>
        <h1>Đổi mật khẩu</h1>
        {batBuoc && <p>Bạn đang dùng mật khẩu tạm. Đặt mật khẩu riêng để xem và nộp các khoản của hộ mình.</p>}
      </div>
      <ErrorAlert message={submitError} />
      <Field label={batBuoc ? "Mật khẩu tạm" : "Mật khẩu đang dùng"} required error={errors.cu}>
        {(p) => <input {...p} autoComplete="current-password" {...bind("cu")} />}
      </Field>
      <Field label="Mật khẩu mới" required error={errors.moi} hint="Ít nhất 6 ký tự">
        {(p) => <input {...p} autoComplete="new-password" {...bind("moi")} />}
      </Field>
      <Field label="Nhập lại mật khẩu mới" required error={errors.nhapLai}>
        {(p) => <input {...p} autoComplete="new-password" {...bind("nhapLai")} />}
      </Field>
      <div className="change-password-actions">
        <button type="submit" className="btn btn-primary" disabled={dangLuu}>
          {dangLuu ? "Đang lưu..." : "Đổi mật khẩu"}
        </button>
        {!batBuoc && (
          <Link className="btn btn-secondary" to="/cu-dan">
            Quay lại
          </Link>
        )}
      </div>
    </form>
  );
}

export default DoiMatKhauPage;
