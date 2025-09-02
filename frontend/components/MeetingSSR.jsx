import { cookies } from "next/headers";
import MeetingClient from "./MeetingClient";
import { API_BASE } from "../utils/api";

export default async function MeetingSSR({ params }) {
  const { code } = params;   // 從動態路由拿 code
  console.log("SSR code:", code);

  let meetingData = null;
  let res;

  try {
    const cookieStore = cookies();
    const cookieHeader = cookieStore.getAll().map(c => `${c.name}=${c.value}`).join("; ");

    // res = await fetch(`http://localhost:8080/api/meetings/${code}`, {
    res = await fetch(`${API_BASE}/api/meetings/${code}`, {  
      method: "GET",
      cache: "no-store",
      headers: { Cookie: cookieHeader },
    });

    console.log("API 狀態碼:", res.status);

    if (res.ok) {
      meetingData = await res.json();
      console.log("取得的資料:", meetingData);
    }
  } catch (err) {
    console.error("SSR 取得會議資料失敗:", err);
    if (res) console.warn("API 回應錯誤:", res.status);
  }

  return <MeetingClient code={code} initialMeetingData={meetingData} />;
}
