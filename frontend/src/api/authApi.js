import apiClient from "./apiClient";

/**
 * Đăng nhập
 * POST /api/auth/login
 * @param {string} username 
 * @param {string} password 
 * @returns {Promise<{token: string, username: string, role: string}>}
 */
export const loginApi = async (username, password) => {
  const response = await apiClient.post("/auth/login", {
    username,
    password,
  });
  return response.data; // { token, username, role }
};
