// app/auth/callback/route.ts
import { NextResponse } from 'next/server';

function getBackendBase() {
  const raw =
    process.env.BACKEND_BASE_URL ||
    process.env.NEXT_PUBLIC_API_BASE ||
    'http://localhost:8080';
  return typeof raw === 'string' ? raw.replace(/\/+$/, '') : 'http://localhost:8080';
}

function getFrontendBase(fallbackOrigin: string) {
  const raw =
    process.env.FRONTEND_BASE_URL ||            // ← 雲端必填
    process.env.NEXT_PUBLIC_FRONTEND_BASE ||    // （可選）
    fallbackOrigin || 'http://localhost:3000';
  return typeof raw === 'string' ? raw.replace(/\/+$/, '') : 'http://localhost:3000';
}

export async function GET(req: Request) {
  const url = new URL(req.url);
  const code = url.searchParams.get('code');
  const next = url.searchParams.get('next') || '/';

  // 不再用 url.origin，改用顯式前端網域
  const FE_BASE = getFrontendBase(url.origin);
  const redirectTo = (path: string) => NextResponse.redirect(new URL(path, FE_BASE));

  if (!code) return redirectTo(next);

  try {
    const BACKEND = getBackendBase();
    const r = await fetch(`${BACKEND}/api/auth/exchange?code=${encodeURIComponent(code)}`, { cache: 'no-store' });
    if (!r.ok) return redirectTo(`/?auth_error=exchange_${r.status}`);

    const data: any = await r.json().catch(() => ({}));
    const jwt = data?.jwt;
    if (!jwt) return redirectTo('/?auth_error=no_jwt');

    const res = redirectTo(next);
    res.cookies.set('jwt', jwt, {
      httpOnly: true,
      secure: process.env.NODE_ENV === 'production',
      sameSite: 'lax',
      path: '/',
      maxAge: 60 * 60 * 24 * 7,
    });
    return res;
  } catch (e: any) {
    console.error('[callback] fatal:', e?.stack || e);
    return redirectTo('/?auth_error=callback_500');
  }
}
