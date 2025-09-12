import { NextResponse } from 'next/server';

function getBackendBase() {
  const raw =
    process.env.BACKEND_BASE_URL || // 建議改用這個 server-only 變數
    process.env.NEXT_PUBLIC_API_BASE || // 仍相容你的舊變數
    'http://localhost:8080';            // 本機預設，避免 build 炸掉
  return typeof raw === 'string' ? raw.replace(/\/+$/, '') : 'http://localhost:8080';
}

export async function GET(req: Request) {
  const BACKEND = getBackendBase();
  const auth = req.headers.get('authorization');
  if (!auth) return NextResponse.json({ error: 'unauthenticated' }, { status: 401 });

  const r = await fetch(`${BACKEND}/api/auth/user-info`, {
    headers: { Authorization: auth },
    cache: 'no-store',
  });
  const data = await r.json().catch(() => ({}));
  return NextResponse.json(data, { status: r.status });
}
