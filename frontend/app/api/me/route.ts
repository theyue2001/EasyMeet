import { NextResponse } from 'next/server';
import { cookies } from 'next/headers';

function getBackendBase() {
  const raw =
    process.env.BACKEND_BASE_URL || // 建議改用這個 server-only 變數
    process.env.NEXT_PUBLIC_API_BASE || // 仍相容你的舊變數
    'http://localhost:8080';            // 本機預設，避免 build 炸掉
  return typeof raw === 'string' ? raw.replace(/\/+$/, '') : 'http://localhost:8080';
}

export async function GET() {
  const BACKEND = getBackendBase();
  const jwt = (await cookies()).get('jwt')?.value;
  if (!jwt) return NextResponse.json({ error: 'unauthenticated' }, { status: 401 });

  const r = await fetch(`${BACKEND}/api/auth/user-info`, {
    headers: { Authorization: `Bearer ${jwt}` },
    cache: 'no-store',
  });
  const data = await r.json().catch(() => ({}));
  return NextResponse.json(data, { status: r.status });
}
