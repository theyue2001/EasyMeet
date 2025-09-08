import { NextResponse } from 'next/server';

const BACKEND = process.env.NEXT_PUBLIC_API_BASE?.trim() || 'http://localhost:8080';

export async function GET(req: Request) {
  const url = new URL(req.url);
  const code = url.searchParams.get('code');
  const next = url.searchParams.get('next') || '/';
  const redirectTo = (path: string) => NextResponse.redirect(new URL(path, url.origin));

  if (!code) return redirectTo(next);

  try {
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
