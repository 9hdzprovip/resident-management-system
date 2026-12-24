import { Link, Navigate, Outlet, useLocation } from "react-router-dom";
import Icon from "../components/ui/Icon";
import LogoMark from "../components/ui/LogoMark";
import { phaiDoiMatKhau, xoaPhien } from "../utils/phien";
import "./CuDanLayout.css";

const DOI_MAT_KHAU = "/cu-dan/doi-mat-khau";

function CuDanLayout() {
  const { pathname } = useLocation();
  const batBuocDoi = phaiDoiMatKhau();

  // Backend cũng từ chối mọi API cư dân khi còn mật khẩu tạm
  if (batBuocDoi && pathname !== DOI_MAT_KHAU) {
    return <Navigate to={DOI_MAT_KHAU} replace />;
  }

  const handleLogout = () => {
    xoaPhien();
    window.location.href = "/login";
  };

  return (
    <div className="resident">
      <header className="resident-bar">
        <div>
          <Link to="/cu-dan" className="resident-brand" aria-label="Trang chính">
            <LogoMark size={32} />
            <span>SKYLINE</span>
          </Link>
          <nav aria-label="Tài khoản">
            {!batBuocDoi && <Link to={DOI_MAT_KHAU}>Đổi mật khẩu</Link>}
            <button type="button" onClick={handleLogout}>
              <Icon name="logout" />
              Đăng xuất
            </button>
          </nav>
        </div>
      </header>
      <main className="resident-content">
        <Outlet />
      </main>
    </div>
  );
}

export default CuDanLayout;
