import EmptyState from "./ui/EmptyState";

function NoPermission() {
  return (
    <EmptyState icon="lock" title="Không có quyền truy cập">
      <p>Tài khoản của bạn không dùng được chức năng này. Vui lòng liên hệ quản trị viên để được cấp quyền.</p>
    </EmptyState>
  );
}

export default NoPermission;
