'use client'
import React, { useState } from 'react';
import { useRouter } from 'next/navigation';
// import { API_BASE } from "../utils/api";
import { apiUrl } from "../utils/config";

export default function LoginClient({ defaultEmail }) {
  const [email, setEmail] = useState(defaultEmail || '');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const router = useRouter();

  const handleSendCode = async () => {
    if (!email) { setError('請輸入 Email'); return; }
    setError(''); setLoading(true);

    try {
      const res = await fetch(apiUrl('/api/auth/send-code'), {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email }),
        cache: 'no-store'
      });
      const data = await res.json().catch(() => ({}));

      if (res.ok) {
        router.push(`/verify-code?email=${encodeURIComponent(email)}`);
      } else {
        const code = data.code || 'UNKNOWN_ERROR';
        const msg =
          code === 'MAIL_NOT_CONFIGURED' ? '郵件服務未設定，請聯絡管理員。' :
          code === 'MAIL_SEND_FAILED'   ? '寄信失敗，請稍後再試或改用 Google 登入。' :
          data.error || '發送失敗，請稍後再試。';
        setError(msg);
      }
    } catch {
      setError('連線失敗，請稍後再試。');
    } finally {
      setLoading(false);
    }
  };

  return (
     <div className="min-h-screen bg-blue-600 flex items-center justify-center px-4">
      <div className="w-full max-w-sm text-white text-center">
        <h1 className="text-2xl font-semibold mb-2">Welcome to EasyMeet.</h1>
        <p className="text-white/80 text-sm mb-6">使用 Email 或 Gmail 登入 / 註冊</p>

        <div className="bg-white/10 backdrop-blur-xl p-8 rounded-2xl border border-white/30 shadow-[0_8px_32px_rgba(0,0,0,0.2)] space-y-5">
          <input
            type="email"
            name="email"
            placeholder="請輸入 Email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            autoComplete="email" // ✅ 啟用自動完成
            className="w-full px-4 py-3 rounded-lg bg-white/5 text-white border border-white/20 focus:outline-none focus:ring-2 focus:ring-white/40 placeholder-white/60"
          />
          {error && <p className="text-red-200 text-sm">{error}</p>}

          <button
            onClick={handleSendCode}
            className="w-full bg-white text-blue-600 font-semibold py-3 rounded-lg hover:bg-blue-100 transition"
          >
            發送驗證碼
          </button>
        </div>

        <p className="text-white/70 text-xs mt-6">掌握時間 掌握效率</p>
      </div>
    </div>
  );
};

