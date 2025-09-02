import { cookies } from 'next/headers';
import HeaderClient from './HeaderClient';
import { API_BASE } from "../utils/api";

async function getUserFromServer() {
  try {
    const cookieStore = await cookies(); // 取得請求的 cookies
    const sessionCookie = cookieStore.get('jwt');
    if (!sessionCookie) return null;

    // const res = await fetch('http://localhost:8080/api/user-info', {
    const res = await fetch(`${API_BASE}/api/user-info`, {
      headers: { Cookie: `jwt=${sessionCookie.value}` },
      cache: 'no-store',
    });

    if (!res.ok) return null;
    return res.json();
  } catch (err) {
    console.log('SSR 用戶獲取失敗:', err);
    return null;
  }
}

export default async function HeaderSSR() {
  const initialUser = await getUserFromServer();

  return <HeaderClient initialUser={initialUser} />;
}
