import { NextResponse } from 'next/server';
import { cookies } from 'next/headers';

function getBackendBase() {
  const raw =
    process.env.BACKEND_BASE_URL ||
    process.env.NEXT_PUBLIC_API_BASE ||
    'http://localhost:8080';
  return typeof raw === 'string' ? raw.replace(/\/+$/, '') : 'http://localhost:8080';
}

export async function POST() {
  try {
    const jwt = (await cookies()).get('jwt')?.value ?? null;

    // 先清前端 Cookie（一定成功）
    const res = NextResponse.json({ ok: true });
    res.cookies.set('jwt', '', {
      httpOnly: true,
      secure: process.env.NODE_ENV === 'production',
      sameSite: 'lax',
      path: '/',
      maxAge: 0,
    });

    // 通知後端（best-effort）
    if (jwt) {
      const backend = getBackendBase();
      fetch(`${backend}/api/auth/logout`, {
        method: 'POST',
        headers: { Authorization: `Bearer ${jwt}` },
      }).catch(() => {});
    }
    return res;
  } catch (err) {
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
