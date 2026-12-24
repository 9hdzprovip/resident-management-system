import { Navigate, useLocation } from "react-router-dom";
import { duongDanDangNhap, trangChu } from "../utils/phien";

/**
 * Chưa đăng nhập thì chuyển sang trang đăng nhập.
 *
 * @param khuVuc "/admin" hoặc "/cu-dan"; vào nhầm khu vực thì được đưa về trang chủ của mình
 */
function ProtectedRoute({ khuVuc, children }) {
  const location = useLocation();

  const role = localStorage.getItem("role");

  if (!localStorage.getItem("token") || !role) {
    return <Navigate to={duongDanDangNhap(location)} replace />;
  }
  if (khuVuc && khuVuc !== trangChu(role)) {
    return <Navigate to={trangChu(role)} replace />;
  }

  return children;
}

export default ProtectedRoute;
