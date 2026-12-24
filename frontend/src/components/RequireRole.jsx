import { Outlet } from "react-router-dom";
import NoPermission from "./NoPermission";

/** Chỉ hiển thị route con khi vai trò hiện tại nằm trong `roles`. */
function RequireRole({ roles }) {
  return roles.includes(localStorage.getItem("role")) ? <Outlet /> : <NoPermission />;
}

export default RequireRole;
