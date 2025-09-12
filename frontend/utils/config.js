// 單一來源管理後端 Base URL
export const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL || 'https://easymeet-backend.onrender.com';

// 小工具：安全組 URL（避免手動拼接少斜線）
export function apiUrl(path = "") {
  if (!path.startsWith("/")) path = `/${path}`;
  return `${API_BASE_URL}${path}`;
}
