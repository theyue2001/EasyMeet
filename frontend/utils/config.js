// utils/config.js
// 單一來源：有完整 fallback，不會出現 undefined
export const API_BASE =
  process.env.NEXT_PUBLIC_API_URL ||
  process.env.NEXT_PUBLIC_API_BASE ||
  process.env.BACKEND_BASE_URL ||
  "http://localhost:8080";

// 兼容舊代碼：有需要就用同一個值
export const API_BASE_URL = API_BASE;

// 安全拼 URL：處理結尾/開頭斜線，並支援已是完整 URL 的情況
export function apiUrl(path = "") {
  if (/^https?:\/\//i.test(path)) return path;      // 已是完整 URL，直接用
  const base = (API_BASE || "").replace(/\/+$/, ""); // 去掉 base 結尾的 '/'
  const p = path.startsWith("/") ? path : `/${path}`;
  if (!base) {
    console.error("[apiUrl] API_BASE 未設定，請檢查環境變數 NEXT_PUBLIC_API_URL");
  }
  return `${base}${p}`;
}
