// app/api/logout/route.ts
import { NextResponse } from 'next/server';
import { cookies } from 'next/headers';

export async function POST() {
  try {
    // 讀請求裡的 jwt（清除前先讀）
    const jwt = (await cookies()).get('jwt')?.value ?? null;

    // 1) 一定先把「前端網域」Cookie 清掉（這是登出的關鍵）
    const res = NextResponse.json({ ok: true });
    res.cookies.set('jwt', '', {
      httpOnly: true,
      secure: process.env.NODE_ENV === 'production',
      sameSite: 'lax',
      path: '/',
      maxAge: 0,
    });

    // 2) （選擇性）通知後端登出；失敗也不要影響回應
    const backend = (process.env.NEXT_PUBLIC_API_BASE || '').trim();
    if (jwt && backend.startsWith('http')) {
      fetch(`${backend}/api/auth/logout`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${jwt}` },
      }).catch(() => {});
    }

    return res;
  } catch (err) {
    console.error('[api/logout] error:', err);
    // 就算這裡出錯，也回 200，避免前端看到 500
    const res = NextResponse.json({ ok: false });
    res.cookies.set('jwt', '', {
      httpOnly: true,
      secure: process.env.NODE_ENV === 'production',
      sameSite: 'lax',
      path: '/',
      maxAge: 0,
    });
    return res;
  }
}
