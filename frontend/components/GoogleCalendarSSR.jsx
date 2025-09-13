// app/calendar/page.jsx
import { cookies } from "next/headers";
import GoogleCalendarClient from "./GoogleCalendarClient";
import { API_BASE } from "../utils/api";

// 讓此頁每次請求都重新取資料（避免快取）
export const dynamic = "force-dynamic";

// async function getInitialData() {
//   try {
//     const cookieStore = await cookies();
//     const jwt = cookieStore.get("jwt")?.value;

//     // 未登入：回傳空資料，頁面不會報錯
//     if (!jwt) {
//       return {
//         user: null,
//         myMeetings: [],
//         otherMeetings: [],
//         events: [],
//         categories: {},
//         status: "請先登入，才可以取得行程",
//       };
//     }

//     const headers = { Cookie: `jwt=${jwt}` };

//     const [userRes, myMeetingsRes, otherMeetingsRes, eventsRes] = await Promise.all([
//       fetch(`${API_BASE}/api/user-info`, { headers, cache: "no-store" }),
//       fetch(`${API_BASE}/api/meetings/my`, { headers, cache: "no-store" }),
//       fetch(`${API_BASE}/api/meetings/participated`, { headers, cache: "no-store" }),
//       fetch(`${API_BASE}/api/calendar/events`, { headers, cache: "no-store" }),
//     ]);

//     const user = userRes.ok ? await userRes.json() : null;
//     const myMeetings = myMeetingsRes.ok ? await myMeetingsRes.json() : [];
//     const otherMeetings = otherMeetingsRes.ok ? await otherMeetingsRes.json() : [];

//     const eventsJson = eventsRes.ok ? await eventsRes.json() : {};
//     const items = eventsJson?.data?.items || eventsJson?.items || [];
//     const events = items.map((event) => ({
//       id: event.id,
//       title: event.summary || "（無標題）",
//       start: event.start?.dateTime || event.start?.date,
//       end: event.end?.dateTime || event.end?.date,
//       allDay: !event.start?.dateTime,
//       calendarName: event.organizer?.displayName || "未知類別",
//     }));

//     const categories = user
//       ? { [user.name]: true, Tasks: true, 生日: true }
//       : {};

//     return {
//       user,
//       myMeetings,
//       otherMeetings,
//       events,
//       categories,
//       status: user ? "行程取得成功" : "請先登入，才可以取得行程",
//     };
//   } catch (err) {
//     console.error("SSR 初始資料取得失敗:", err);
//     return {
//       user: null,
//       myMeetings: [],
//       otherMeetings: [],
//       events: [],
//       categories: {},
//       status: "取得行程失敗，請確認權限或重新登入",
//     };
//   }
// }

// export default async function CalendarPage() {
//   const initialData = await getInitialData();
//   return <GoogleCalendarClient initialData={initialData} />;
// }

async function getInitialData() {
  // 不要在 SSR 去讀 cookies() 然後塞 Cookie header 打受保護 API
  return {
    user: null,
    myMeetings: [],
    otherMeetings: [],
    events: [],
    categories: {},
    status: "請先登入，才可以取得行程",
  };
}

export default async function CalendarPage() {
  const initialData = await getInitialData();
  return <GoogleCalendarClient initialData={initialData} />;
}