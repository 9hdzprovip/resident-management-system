import { Navigate, useLocation } from "react-router-dom";
import { duongDanDangNhap } from "../utils/phien";

/** Chưa đăng nhập thì chuyển sang trang đăng nhập. */
function ProtectedRoute({ children }) {
  const location = useLocation();

  if (!localStorage.getItem("token") || !localStorage.getItem("role")) {
    return <Navigate to={duongDanDangNhap(location)} replace />;
  }

  return children;
}

export default ProtectedRoute;
