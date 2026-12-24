/** Thông báo để hiển thị từ lỗi API: ưu tiên lỗi từng trường, rồi tới message của backend. */
export const apiErrorMessage = (err, fallback = "Có lỗi xảy ra!") => {
  const data = err.response?.data;
  const fieldErrors = Object.values(data?.errors ?? {});
  return fieldErrors.length > 0 ? fieldErrors.join(". ") : data?.message || fallback;
};
