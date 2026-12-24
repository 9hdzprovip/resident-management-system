/**
 * Chuyển trình duyệt sang trang của cổng thanh toán.
 * VNPAY mở bằng địa chỉ; SePay bắt buộc gửi form POST nên backend trả thêm `truong`.
 */
export const moTrangThanhToan = ({ url, truong }) => {
  if (!truong) {
    window.location.assign(url);
    return;
  }
  const form = document.createElement("form");
  form.method = "POST";
  form.action = url;
  form.hidden = true;
  Object.entries(truong).forEach(([name, value]) => {
    const input = document.createElement("input");
    input.type = "hidden";
    input.name = name;
    input.value = value;
    form.append(input);
  });
  document.body.append(form);
  form.submit();
  // Bấm Quay lại có thể dựng lại trang cũ, không để form nằm lại
  form.remove();
};
