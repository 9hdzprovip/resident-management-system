import { useState } from "react";
import { NavLink, Outlet } from "react-router-dom";
import Icon from "../components/ui/Icon";
import LogoMark from "../components/ui/LogoMark";
import { ROLE_LABELS } from "../utils/labels";
import "./AdminLayout.css";

const NAV_GROUPS = [
  { items: [{ path: "/admin/dashboard", label: "Tổng quan", icon: "overview" }] },
  {
    title: "Dân cư",
    items: [
      { path: "/admin/ho-khau", label: "Hộ khẩu", icon: "home" },
      { path: "/admin/nhan-khau", label: "Nhân khẩu", icon: "users" },
      { path: "/admin/bien-dong", label: "Biến động", icon: "history" },
    ],
  },
  {
    title: "Thu phí",
    items: [
      { path: "/admin/dot-thu-phi", label: "Đợt thu phí", icon: "calendar" },
      { path: "/admin/thu-phi-ho-khau", label: "Thu phí hộ khẩu", icon: "wallet" },
      { path: "/admin/doi-soat", label: "Đối soát", icon: "reconcile", roles: ["ADMIN", "KETOAN"] },
    ],
  },
  {
    title: "Hệ thống",
    items: [{ path: "/admin/tai-khoan", label: "Tài khoản", icon: "account", roles: ["ADMIN"] }],
  },
];

function AdminLayout() {
  const [menuOpen, setMenuOpen] = useState(false);
  const role = localStorage.getItem("role") || "";
  const username = localStorage.getItem("username") || "";
  const navGroups = NAV_GROUPS.map((group) => ({
    ...group,
    items: group.items.filter((item) => !item.roles || item.roles.includes(role)),
  })).filter((group) => group.items.length > 0);

  const handleLogout = () => {
    localStorage.removeItem("token");
    localStorage.removeItem("username");
    localStorage.removeItem("role");
    // Tải lại hẳn trang để xoá mọi dữ liệu còn trong bộ nhớ
    window.location.href = "/login";
  };

  return (
    <div className={`shell${menuOpen ? " shell-open" : ""}`}>
      <a className="skip-link" href="#noi-dung">
        Tới nội dung chính
      </a>

      <aside className="rail" onKeyDown={(e) => e.key === "Escape" && setMenuOpen(false)}>
        <div className="rail-top">
          <div className="brand">
            <LogoMark size={34} />
            <span>SKYLINE MANAGER</span>
          </div>
          <button
            type="button"
            className="rail-toggle"
            aria-expanded={menuOpen}
            aria-controls="menu-chinh"
            aria-label={menuOpen ? "Đóng menu" : "Mở menu"}
            onClick={() => setMenuOpen((open) => !open)}
          >
            <Icon name={menuOpen ? "close" : "menu"} size={22} />
          </button>
        </div>

        <div className="rail-body" id="menu-chinh">
          <nav aria-label="Menu chính">
            {navGroups.map((group) => (
              <div className="nav-group" key={group.title ?? "chung"}>
                {group.title && <p>{group.title}</p>}
                {group.items.map((item) => (
                  <NavLink key={item.path} to={item.path} className="nav-link" onClick={() => setMenuOpen(false)}>
                    <Icon name={item.icon} size={19} />
                    {item.label}
                  </NavLink>
                ))}
              </div>
            ))}
          </nav>

          <div className="rail-user">
            <div>
              <strong>{username}</strong>
              <span>{ROLE_LABELS[role] || role}</span>
            </div>
            <button type="button" onClick={handleLogout}>
              <Icon name="logout" size={17} />
              Đăng xuất
            </button>
          </div>
        </div>
      </aside>

      <main className="content" id="noi-dung" tabIndex={-1}>
        <Outlet />
      </main>
    </div>
  );
}

export default AdminLayout;
