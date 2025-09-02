// import { apiUrl } from "../utils/config";
import { apiUrl, API_BASE_URL } from "../utils/config";

// 物件轉 query string（GET 用）
function toQuery(params = {}) {
  const usp = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v === undefined || v === null) return;
    if (Array.isArray(v)) v.forEach(i => usp.append(k, i));
    else usp.set(k, String(v));
  });
  const s = usp.toString();
  return s ? `?${s}` : "";
}

async function request(path, { params, headers, body, ...rest } = {}) {
  const url = apiUrl(path) + toQuery(params);

  const res = await fetch(url, {
    credentials: "include", // 需要帶 cookie/session 就留著
    headers: {
      // GET 不一定需要 Content-Type，放在這裡也不會出錯
      "Content-Type": "application/json",
      ...headers,
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
    ...rest,
  });

  // 非 2xx/3xx 視為錯誤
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

  // 沒內容
  if (res.status === 204) return null;

  // 回傳 JSON 或純文字
  const ct = res.headers.get("content-type") || "";
  if (ct.includes("application/json")) return res.json();
  return res.text();
}

export const api = {
  get: (path, options = {}) =>
    request(path, { method: "GET", ...options }),

  post: (path, body, options = {}) =>
    request(path, { method: "POST", body, ...options }),

  put: (path, body, options = {}) =>
    request(path, { method: "PUT", body, ...options }),

  patch: (path, body, options = {}) =>
    request(path, { method: "PATCH", body, ...options }),

  delete: (path, options = {}) =>
    request(path, { method: "DELETE", ...options }),
};
// export const API_BASE =
//   process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://localhost:8080';
// OAuth base URL 與一般 API 共用同一環境變數，避免部署時預設指向 localhost
export const API_BASE = API_BASE_URL ?? 'http://localhost:8080';

// export const googleAuthUrl = (redirectUri, params = {}) => {
//   const url = new URL(`${API_BASE}/oauth2/authorization/google`);
//   if (redirectUri) url.searchParams.set('redirect_uri', redirectUri);
//   Object.entries(params).forEach(([key, value]) =>
//     url.searchParams.set(key, value)
//   );
//   return url.toString();
// };

export const googleAuthUrl = () => {
  return `${API_BASE}/oauth2/authorization/google`;
};