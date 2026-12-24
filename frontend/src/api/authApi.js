import apiClient from "./apiClient";

/**
 * Đăng nhập
 * POST /api/auth/login
 * @param {string} username 
 * @param {string} password 
 * @returns {Promise<{token: string, username: string, role: string, phaiDoiMatKhau: boolean}>}
 */
export const loginApi = async (username, password) => {
  const response = await apiClient.post("/auth/login", {
    username,
    password,
  });
  return response.data;
};

/** Đổi mật khẩu của chính mình, cần mật khẩu đang dùng */
export const doiMatKhauApi = async (matKhauCu, matKhauMoi) => {
  await apiClient.post("/auth/doi-mat-khau", { matKhauCu, matKhauMoi });
};
