//從 ../utils/config 匯入兩個變數：
// apiUrl：一個函式，通常用來把相對路徑轉成完整 API URL。
// API_BASE_URL：環境變數設定的 API 主機位址（例如後端 server 的 domain）。
import { apiUrl, API_BASE_URL } from "../utils/config";

// 以下函式把 JavaScript 物件轉換成網址的 query string（專門給 GET 請求用）
function toQuery(params = {}) {

  //建立一個 URLSearchParams 物件，專門用來組合 query string。
  const usp = new URLSearchParams();
  //把傳入的 params（物件）轉成 key-value 陣列，逐一處理。
  Object.entries(params).forEach(([k, v]) => {
    if (v === undefined || v === null) return;

    //如果值是陣列，代表同一個 key 有多個值，就一個個 append 進去（例如 ?tag=a&tag=b）
    if (Array.isArray(v)) v.forEach(i => usp.append(k, i));
    else usp.set(k, String(v)); //否則就直接設成字串，例如 ?page=2
  });
  const s = usp.toString();
  return s ? `?${s}` : "";
}

//定義一個 核心請求函式 request，所有 API 呼叫都會走這裡
// path：API 路徑（例如 /users）。
// params：要附加的 query 參數。
// headers：額外的 HTTP 標頭。
// body：要傳送的資料（POST/PUT 用）。
// ...rest：其他 fetch 支援的選項。
async function request(path, { params, headers, body, ...rest } = {}) {
  const url = apiUrl(path) + toQuery(params);

  const token = typeof window !== 'undefined' ? localStorage.getItem('token') : null;

  const res = await fetch(url, {
    credentials: "include", // 需要帶 cookie/session 就留著
    headers: {
      // GET 不一定需要 Content-Type，放在這裡也不會出錯
      "Content-Type": "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...headers,
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
    ...rest,
  });

  // 非 2xx/3xx 視為錯誤 
  // 嘗試從 response 取出錯誤訊息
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


//封裝常用的 HTTP 方法，讓你在前端呼叫 API 更簡潔：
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
// 如果有設定 API_BASE_URL 就用它，否則預設用本地端後端 http://localhost:8080。避免部署時誤連到 localhost
export const API_BASE =
  // process.env.NEXT_PUBLIC_API_BASE ||     // <- 客戶端 (Header 中) 會用到
  // process.env.BACKEND_BASE_URL ||         // <- 伺服端 route.ts 也能讀
  // 'http://localhost:8080';                // 安全預設 (本機)
  API_BASE_URL ||
  process.env.BACKEND_BASE_URL || // 伺服端 route.ts 也能讀
  'http://localhost:8080'; //` 安全預設 (本機)

export const googleAuthUrl = () => {
  return `${API_BASE}/oauth2/authorization/google`;
};