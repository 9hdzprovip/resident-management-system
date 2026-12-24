// frontend/src/pages/login/LoginPage.jsx
import { useState } from "react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { loginApi } from "../../api/authApi";
import ErrorAlert from "../../components/ui/ErrorAlert";
import Field from "../../components/ui/Field";
import Icon from "../../components/ui/Icon";
import LogoMark from "../../components/ui/LogoMark";
import { apiErrorMessage } from "../../utils/apiError";
import { luuPhien, trangSauDangNhap } from "../../utils/phien";
import "./Login.css";

function LoginPage() {
  const navigate = useNavigate();
  const { search } = useLocation();

  const [showPass, setShowPass] = useState(false);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  // Nếu đã đăng nhập rồi thì không cho ở lại /login nữa
  if (localStorage.getItem("token") && localStorage.getItem("role")) {
    return <Navigate to={trangSauDangNhap(search, localStorage.getItem("role"))} replace />;
  }

  const handleLogin = async (e) => {
    e.preventDefault();
    setError("");

    if (!username || !password) {
      setError("Vui lòng nhập đầy đủ tên đăng nhập và mật khẩu.");
      return;
    }

    try {
      setLoading(true);
      const data = await loginApi(username, password);

      luuPhien(data);
      navigate(trangSauDangNhap(search, data.role), { replace: true });
    } catch (err) {
      console.error(err);
      setError(apiErrorMessage(err, "Không kết nối được máy chủ. Vui lòng thử lại."));
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="login">
      <div className="login-wall">
        <div className="login-brand">
          <LogoMark size={104} />
          <p>SKYLINE MANAGER</p>
        </div>
      </div>

      <form className="login-form" onSubmit={handleLogin} noValidate>
        <div>
          <h1>Đăng nhập</h1>
          <p>Dành cho cư dân và ban quản lý</p>
        </div>

        <ErrorAlert message={error} />

        <Field label="Tên đăng nhập" hint="Cư dân dùng số hộ khẩu, ví dụ HK001">
          {(p) => (
            <input
              {...p}
              type="text"
              autoComplete="username"
              autoCapitalize="none"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
            />
          )}
        </Field>

        <Field label="Mật khẩu">
          {(p) => (
            <div className="password">
              <input
                {...p}
                type={showPass ? "text" : "password"}
                autoComplete="current-password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
              <button
                type="button"
                className="icon-btn"
                onClick={() => setShowPass(!showPass)}
                aria-label={showPass ? "Ẩn mật khẩu" : "Hiện mật khẩu"}
              >
                <Icon name={showPass ? "eyeOff" : "eye"} size={20} />
              </button>
            </div>
          )}
        </Field>

        <button type="submit" className="btn btn-primary" disabled={loading}>
          {loading ? "Đang đăng nhập..." : "Đăng nhập"}
        </button>
      </form>
    </main>
  );
}

export default LoginPage;
