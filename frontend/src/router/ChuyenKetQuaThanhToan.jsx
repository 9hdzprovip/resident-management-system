import { Navigate, useLocation } from "react-router-dom";
import { KET_QUA_THANH_TOAN, trangChu } from "../utils/phien";

/** Từ cổng thanh toán quay về, chuyển sang trang kết quả của cán bộ hoặc của cư dân. */
function ChuyenKetQuaThanhToan() {
  const { search } = useLocation();
  return <Navigate to={`${trangChu(localStorage.getItem("role"))}${KET_QUA_THANH_TOAN}${search}`} replace />;
}

export default ChuyenKetQuaThanhToan;
