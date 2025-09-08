import { NextResponse } from 'next/server';
import { cookies } from 'next/headers';
const BACKEND = process.env.NEXT_PUBLIC_API_BASE!.trim();

export async function GET() {
  const jwt = (await cookies()).get('jwt')?.value;
  if (!jwt) return NextResponse.json({ error: 'unauthenticated' }, { status: 401 });

  const r = await fetch(`${BACKEND}/api/auth/user-info`, {
    headers: { Authorization: `Bearer ${jwt}` },
    cache: 'no-store',
  });
  const data = await r.json().catch(() => ({}));
  return NextResponse.json(data, { status: r.status });
}
