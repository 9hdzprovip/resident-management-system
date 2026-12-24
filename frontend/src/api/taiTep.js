import apiClient from "./apiClient";

/** Tên file backend đặt trong Content-Disposition, chỉ gồm chữ không dấu. */
export const tenTep = (header) => /filename="([^"]+)"/.exec(header ?? "")?.[1] ?? "tai-ve";

/**
 * Tải file từ API rồi lưu về máy. Không dùng link thẳng được vì API cần token.
 * Khi lỗi, backend vẫn trả JSON nhưng axios đưa về Blob, nên đọc lại để apiErrorMessage hiểu.
 */
export const taiTep = async (duongDan, params) => {
  let response;
  try {
    response = await apiClient.get(duongDan, { params, responseType: "blob" });
  } catch (err) {
    if (err.response?.data instanceof Blob) {
      err.response.data = await err.response.data
        .text()
        .then(JSON.parse)
        .catch(() => null);
    }
    throw err;
  }
  const url = URL.createObjectURL(response.data);
  const a = document.createElement("a");
  a.href = url;
  a.download = tenTep(response.headers["content-disposition"]);
  document.body.append(a);
  a.click();
  a.remove();
  // Thu hồi ngay thì một số trình duyệt chưa kịp đọc file
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
};
