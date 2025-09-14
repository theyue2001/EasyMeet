'use client'
import React, { useState } from 'react';
import { useRouter } from 'next/navigation';
// import { API_BASE } from "../utils/api";
import { apiUrl } from "../utils/config";

export default function LoginClient({ defaultEmail }) {
  const [email, setEmail] = useState(defaultEmail || '');
  const [error, setError] = useState('');
  const router = useRouter();

  const handleSendCode = async () => {
    if (!email) {
      setError('請輸入 Email');
      return;
    }

  // 先導頁到輸入驗證碼畫面（使用者不用等）
    //router.push('/VerifyCode?email=' + email);
    router.push(`/VerifyCode?email=${encodeURIComponent(email)}`);
    // 再把寄信請求丟出去（就算畫面已導頁也會送出）
    // fetch(`${API_BASE}/api/auth/send-code`, {
    fetch(apiUrl('/api/auth/send-code'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email }),
      keepalive: true,               // 🔹可選：頁面跳轉時仍嘗試送出
      cache: 'no-store'
    }).catch((err) => {
      // 可在 /verify-code 頁面提供「重新寄送」按鈕，這裡只記錄
      console.error('send-code failed:', err);
    });
  };

  
  //   try {
  //     await fetch(`${API_BASE}/api/auth/send-code`, {
  //       method: 'POST',
  //       headers: { 'Content-Type': 'application/json' },
  //       body: JSON.stringify({ email })
  //     });
  //     router.push('/VerifyCode?email=' + email);
  //   } catch (err) {
  //     console.error(err);
  //     setError('發送驗證碼失敗，請確認 Email');
  //   }
  // };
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

