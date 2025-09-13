import { apiUrl } from "../utils/config";

function toQuery(params = {}) {
  const usp = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v == null) return;
    Array.isArray(v) ? v.forEach(i => usp.append(k, i)) : usp.set(k, String(v));
  });
  const s = usp.toString();
  return s ? `?${s}` : "";
}

async function request(path, { params, headers = {}, body, ...rest } = {}) {
  const url = apiUrl(path) + toQuery(params);

  let token = null;
  if (typeof window !== "undefined") {
    try { token = sessionStorage.getItem("jwt"); } catch {}
  }

  const outHeaders = {
    ...(body !== undefined ? { "Content-Type": "application/json" } : {}),
    ...headers,
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };

  const res = await fetch(url, {
    credentials: "include",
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

export const api = {
  get:    (path, options = {})       => request(path, { method: "GET",    ...options }),
  post:   (path, body, options = {}) => request(path, { method: "POST",   body, ...options }),
  put:    (path, body, options = {}) => request(path, { method: "PUT",    body, ...options }),
  patch:  (path, body, options = {}) => request(path, { method: "PATCH",  body, ...options }),
  delete: (path, options = {})       => request(path, { method: "DELETE", ...options }),
};

// 也可保留給其他地方使用
export { API_BASE } from "../utils/config";

// 走後端 proxy 登入（支援 redirect）
export const googleAuthUrl = (redirect) =>
  `${apiUrl("/api/auth/login/google")}?redirect_uri=${encodeURIComponent(
    redirect || (typeof window !== "undefined" ? window.location.href : "/")
  )}`;
