// frontend/src/router/AppRouter.jsx
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import LoginPage from "../pages/login/LoginPage";
import AdminLayout from "../layouts/AdminLayout";
import CuDanLayout from "../layouts/CuDanLayout";
import ProtectedRoute from "./ProtectedRoute";
import ChuyenKetQuaThanhToan from "./ChuyenKetQuaThanhToan";
import RequireRole from "../components/RequireRole";
import DashboardPage from "../pages/admin/dashboard/DashboardPage";
import TaiKhoanPage from "../pages/admin/tai-khoan/TaiKhoanPage";
import HoKhauPage from "../pages/admin/ho-khau/HoKhauPage";
import NhanKhauPage from "../pages/admin/nhan-khau/NhanKhauPage";
import BienDongPage from "../pages/admin/bien-dong/BienDongPage";
import DotThuPhiPage from "../pages/admin/dot-thu-phi/DotThuPhiPage";
import ThuPhiHoKhauPage from "../pages/admin/thu-phi-ho-khau/ThuPhiHoKhauPage";
import DoiSoatPage from "../pages/admin/doi-soat/DoiSoatPage";
import KetQuaThanhToanPage from "../pages/admin/thanh-toan/KetQuaThanhToanPage";
import CuDanPage from "../pages/cu-dan/CuDanPage";
import DoiMatKhauPage from "../pages/cu-dan/DoiMatKhauPage";
import KetQuaNopTienPage from "../pages/cu-dan/KetQuaNopTienPage";

function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Trang login – logic redirect nếu đã đăng nhập sẽ xử lý bên trong LoginPage */}
        <Route path="/login" element={<LoginPage />} />

        {/* Cổng thanh toán đưa về đây (VNPAY_RETURN_URL), dùng chung cho mọi vai trò */}
        <Route
          path="/thanh-toan/ket-qua"
          element={
            <ProtectedRoute>
              <ChuyenKetQuaThanhToan />
            </ProtectedRoute>
          }
        />

        {/* Khu vực /admin có bảo vệ */}
        <Route
          path="/admin"
          element={
            <ProtectedRoute khuVuc="/admin">
              <AdminLayout />
            </ProtectedRoute>
          }
        >
          {/* Khi vào đúng /admin thì đẩy sang /admin/dashboard  */}
          <Route index element={<Navigate to="dashboard" replace />} />

          <Route element={<RequireRole roles={["ADMIN", "TOTRUONG", "KETOAN"]} />}>
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="ho-khau" element={<HoKhauPage />} />
            <Route path="nhan-khau" element={<NhanKhauPage />} />
            <Route path="bien-dong" element={<BienDongPage />} />
            <Route path="dot-thu-phi" element={<DotThuPhiPage />} />
            <Route path="thu-phi-ho-khau" element={<ThuPhiHoKhauPage />} />
          </Route>

          <Route element={<RequireRole roles={["ADMIN", "KETOAN"]} />}>
            <Route path="doi-soat" element={<DoiSoatPage />} />
            <Route path="thanh-toan/ket-qua" element={<KetQuaThanhToanPage />} />
          </Route>

          <Route element={<RequireRole roles={["ADMIN"]} />}>
            <Route path="tai-khoan" element={<TaiKhoanPage />} />
          </Route>
        </Route>

        {/* Cổng cư dân */}
        <Route
          path="/cu-dan"
          element={
            <ProtectedRoute khuVuc="/cu-dan">
              <CuDanLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<CuDanPage />} />
          <Route path="doi-mat-khau" element={<DoiMatKhauPage />} />
          <Route path="thanh-toan/ket-qua" element={<KetQuaNopTienPage />} />
        </Route>

        {/* Root → /login */}
        <Route path="/" element={<Navigate to="/login" replace />} />

        {/* 404 → /login */}
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default AppRouter;