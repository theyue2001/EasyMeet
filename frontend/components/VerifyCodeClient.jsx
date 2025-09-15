'use client'
import React, { useState } from 'react';
import { useRouter } from 'next/navigation';
import { API_BASE } from "../utils/api";

export default function VerifyCodeForm({ email }) {
  const router = useRouter();
  const [code, setCode] = useState('');
  const [error, setError] = useState('');

  const handleVerify = async () => {
    if (!code) {
      setError('請輸入驗證碼');
      return;
    }

    try {
      const res = await fetch(`${API_BASE}/api/auth/verify-code`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include', // 允許 cookie
        body: JSON.stringify({ email, code }),
      });

      // 後端現在會在 body 放 success / user / token
      const data = await res.json().catch(() => ({}));

      if (!res.ok || !data?.success) {
        setError(data?.error || '驗證碼錯誤，請重試');
        return;
      }

      // ✅ 把登入資訊存在前端（你要換成 localStorage 也可以）
      if (data.token) sessionStorage.setItem('jwt', data.token);
      if (data.user)  sessionStorage.setItem('user', JSON.stringify(data.user));

      // （可選）若 body 沒帶 user，也能用 Cookie 再去問一次
      if (!data.user) {
        try {
          const ures = await fetch(`${API_BASE}/api/auth/user-info`, {
            credentials: 'include',
          });
          if (ures.ok) {
            const u = await ures.json();
            sessionStorage.setItem('user', JSON.stringify(u));
          }
        } catch {}
      }

      router.replace('/');
    } catch (e) {
      setError('驗證碼錯誤，請重試');
    }
  };

  return (
    <div className="min-h-screen bg-blue-600 flex items-center justify-center px-4">
      <div className="w-full max-w-sm text-white text-center">
        <h1 className="text-2xl font-semibold mb-2">請輸入驗證碼</h1>
        <p className="text-white/80 text-sm mb-6">{email}</p>

        <div className="bg-white/10 backdrop-blur-xl p-8 rounded-2xl border border-white/30 shadow-[0_8px_32px_rgba(0,0,0,0.2)] space-y-5">
          <input
            type="text"
            placeholder="6 位數驗證碼"
            value={code}
            onChange={(e) => setCode(e.target.value)}
            className="w-full px-4 py-3 rounded-lg bg-white/5 text-white border border-white/20 focus:outline-none focus:ring-2 focus:ring-white/40 placeholder-white/60"
          />
          {error && <p className="text-red-200 text-sm">{error}</p>}

          <button
            onClick={handleVerify}
            className="w-full bg-white text-blue-600 font-semibold py-3 rounded-lg hover:bg-blue-100 transition"
          >
            驗證並登入
          </button>
        </div>

        <p className="text-white/70 text-xs mt-6">5 分鐘內有效</p>
      </div>
    </div>
  );
}
