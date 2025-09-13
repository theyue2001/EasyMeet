// utils/api.js
import { apiUrl } from "../utils/config";

// 組 query string
function toQuery(params = {}) {
  const usp = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v == null) return;
    if (Array.isArray(v)) v.forEach(i => usp.append(k, i));
    else usp.set(k, String(v));
  });
  const s = usp.toString();
  return s ? `?${s}` : "";
}

// 核心請求函式
async function request(path, { params, headers = {}, body, ...rest } = {}) {
  const url = apiUrl(path) + toQuery(params);

  // ⭐ 從 sessionStorage 取 JWT，帶成 Bearer
  let token = null;
  if (typeof window !== "undefined") {
    try { token = sessionStorage.getItem("jwt"); } catch {}
  }

  // 只有有 body 才加 Content-Type，避免多餘的預檢
  const outHeaders = {
    ...(body !== undefined ? { "Content-Type": "application/json" } : {}),
    ...headers,                              // 讓呼叫端可覆寫
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };

  const res = await fetch(url, {
    credentials: "include",                  // 同站情境時仍可用 cookie
    headers: outHeaders,
    body: body !== undefined ? JSON.stringify(body) : undefined,
    cache: "no-store",
    ...rest,
  });

  if (!res.ok) {
    let msg = "";
    try {
      const ct = res.headers.get("content-type") || "";
      if (ct.includes("application/json")) {
        const j = await res.json();
        msg = j.message || j.error || JSON.stringify(j);
      } else {
        msg = await res.text();
      }
    } catch {
      msg = `${res.status} ${res.statusText}`;
    }
    throw new Error(msg || "API request failed");
  }

  if (res.status === 204) return null;

  const ct = res.headers.get("content-type") || "";
  return ct.includes("application/json") ? res.json() : res.text();
}

// 常用方法
export const api = {
  get:    (path, options = {})       => request(path, { method: "GET",    ...options }),
  post:   (path, body, options = {}) => request(path, { method: "POST",   body, ...options }),
  put:    (path, body, options = {}) => request(path, { method: "PUT",    body, ...options }),
  patch:  (path, body, options = {}) => request(path, { method: "PATCH",  body, ...options }),
  delete: (path, options = {})       => request(path, { method: "DELETE", ...options }),
};

// API Base（保留原本的優先序）
export const API_BASE =
  process.env.NEXT_PUBLIC_API_URL ||
  process.env.NEXT_PUBLIC_API_BASE ||
  process.env.BACKEND_BASE_URL ||
  "http://localhost:8080";

// ⭐ 改回先走我們的 login proxy，並支援 redirect
export const googleAuthUrl = (redirect) =>
  `${API_BASE}/api/auth/login/google?redirect_uri=${encodeURIComponent(
    redirect || (typeof window !== "undefined" ? window.location.href : "/")
  )}`;
