'use client';
import { useState, useEffect, useRef } from 'react';
import { useRouter } from 'next/navigation';
import { API_BASE, googleAuthUrl } from "../utils/api";

export default function Header({ initialUser }) {
  const [user, setUser] = useState(initialUser);
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [authToken, setAuthToken] = useState(undefined);
  const [isLoginOpen, setIsLoginOpen] = useState(false);
  // const menuRef = useRef(null);
  const router = useRouter();
  const dropdownRef = useRef(null);   // 取代原本 menuRef 的用途（桌面頭像下拉）
  const mobileMenuRef = useRef(null); // ✅ 新增：手機下拉

  // 1) 先處理 #token，並設定 authToken
  useEffect(() => {
    const hash = typeof window !== 'undefined' ? window.location.hash : '';
    let tokenInHash = null;
    if (hash && hash.includes('token=')) {
      tokenInHash = new URLSearchParams(hash.slice(1)).get('token');
      if (tokenInHash) {
        sessionStorage.setItem('jwt', tokenInHash);
        history.replaceState(null, '', window.location.pathname + window.location.search);
      }
    }
    const existing = typeof window !== 'undefined' ? sessionStorage.getItem('jwt') : null;
    setAuthToken(tokenInHash || existing || null); // ⬅️ 到這裡才算初始化完成
  }, []);

  // 2) token 準備好再打 /user-info
  useEffect(() => {
    if (authToken === undefined) return; // ⬅️ 等初始化完成
    (async () => {
      try {
        const headers = {};
        if (authToken) headers['Authorization'] = `Bearer ${authToken}`;
        const res = await fetch(`${API_BASE}/api/auth/user-info`, {
          method: 'GET',
          credentials: 'include',
          headers,
          cache: 'no-store',
        });
        if (res.ok) setUser(await res.json());
        else if (res.status === 401) setUser(null);
      } catch (e) {
        console.error('取使用者失敗', e);
      }
    })();
  }, [authToken]); // 只在 token 初始化後（null 或字串）觸發

  // 點擊外部關閉選單
  useEffect(() => {
    function handleClickOutside(e) {
      const t = e.target;
      const inDesktopDropdown = dropdownRef.current?.contains(t);
      const inMobileMenu = mobileMenuRef.current?.contains(t);
      if (!inDesktopDropdown && !inMobileMenu) {
        setIsMenuOpen(false);
      }
    }
    // 用 click（不要用 mousedown）
    document.addEventListener('click', handleClickOutside);
    return () => document.removeEventListener('click', handleClickOutside);
  }, []);

  // 導航功能
  const handleGoHome = () => router.push('/');
  const handleGoMyMeetingTime = () => router.push('/meetingtime');
  const handleGoCreateMeeting = () => router.push('/CreateMeetingPage');
  const handleGoAiScheduling = () => router.push('/AiSchedulingPage');

  // 登出
  const handleLogout = async () => {
    try {
      await fetch(`${API_BASE}/api/auth/logout`, {
        method: 'POST',
        credentials: 'include',
        cache: 'no-store',
      });
    } catch (error) {
      console.error('登出失敗:', error);
    } finally {
      sessionStorage.removeItem('jwt');   // ⭐ 清掉 Bearer
      setAuthToken(null);
      setUser(null);
      window.location.href = '/';
    }
  };

  const handleEmailLogin = () => {
    setIsLoginOpen(false);
    router.push('/Login');
  };

  return (
    <>
      {/* 頂部 Header */}
      <div className="w-full relative">
        <div className="flex items-center justify-between py-4 px-6 md:px-10 pointer-events-auto">
          <button
            onClick={handleGoHome}
            className="text-2xl md:text-3xl font-bold"
          >
            EasyMeet.
          </button>

          {/* 📱 漢堡按鈕 (手機版) */}
          <button
            className="md:hidden text-3xl"
            onClick={() => setIsMenuOpen(!isMenuOpen)}
          >
            ☰
          </button>

          {/* 導覽選單 (桌面版) */}
          <div className="hidden md:flex md:flex-row md:items-center space-x-6 text-black font-medium">
            <button onClick={handleGoMyMeetingTime} className="hover:text-blue-600">
              我的會議
            </button>
            <button onClick={handleGoAiScheduling} className="hover:text-blue-600">
              AI 協助排程
            </button>
            <button
              onClick={handleGoCreateMeeting}
              className="text-blue-700 font-bold hover:text-blue-600"
            >
              建立會議
            </button>

            {user ? (
              <div className="relative" ref={dropdownRef}>
                <img
                  src={user.picture}
                  alt="avatar"
                  className="w-8 h-8 rounded-full border-2 border-blue-600 cursor-pointer"
                  onClick={() => setIsMenuOpen(!isMenuOpen)}
                />
                {isMenuOpen && (
                  <div className="absolute right-0 mt-3 w-72 bg-white/10 backdrop-blur-md rounded-xl p-4 text-white z-50">
                    <div className="flex items-center mb-4 space-x-3">
                      <img
                        src={user.picture}
                        alt="avatar"
                        className="w-10 h-10 rounded-full"
                      />
                      <div>
                        <div className="font-semibold">{user.name || '使用者'}</div>
                        <div className="text-xs">{user.email}</div>
                      </div>
                    </div>
                    <div className="flex flex-col space-y-2">
                      <button
                        onClick={() => {
                          const redirect = encodeURIComponent(window.location.href);
                          window.location.href = `${API_BASE}/api/auth/login/google?redirect_uri=${redirect}`;
                        }}
                        className="text-white bg-blue-600 w-full border rounded-lg py-2 hover:bg-blue-400 transition"
                      >
                        切換帳號
                      </button>
                      <button
                        onClick={handleLogout}
                        className="w-full text-blue-600 border rounded-lg py-2 hover:bg-blue-600 hover:text-white transition"
                      >
                        登出
                      </button>
                    </div>
                  </div>
                )}
              </div>
            ) : (
              <button
                onClick={() => setIsLoginOpen(true)}
                className="text-blue-700 font-bold"
              >
                登入 / 註冊
              </button>
            )}
          </div>
        </div>

        {/* 手機版下拉選單 */}
        {isMenuOpen && (
          <div
            ref={mobileMenuRef} // ✅ 新增
            className="absolute right-4 top-[60px] w-48 bg-white/5 backdrop-blur-[10px] border border-white/40 shadow-[0_4px_30px_rgba(0,0,0,0.1)] ring-1 ring-white/10 rounded-lg flex flex-col z-50 md:hidden animate-slideDown pointer-events-auto text-black font-bold"
          >
            <button
              onClick={handleGoMyMeetingTime}
              className="px-4 py-2 hover:bg-white/10 text-left"
            >
              我的會議
            </button>
            <button
              onClick={handleGoAiScheduling}
              className="px-4 py-2 hover:bg-white/10 text-left"
            >
              AI 協助排程
            </button>
            <button
              onClick={handleGoCreateMeeting}
              className="px-4 py-2 font-bold hover:bg-white/10 text-left"
            >
              建立會議
            </button>
            {user ? (
              <button
                onClick={handleLogout}
                className="px-4 py-2 hover:bg-white/10 text-left"
              >
                登出
              </button>
            ) : (
              <button
                onClick={() => setIsLoginOpen(true)}
                className="px-4 py-2 hover:bg-white/10 text-left"
              >
                登入 / 註冊
              </button>
            )}
          </div>
        )}
      </div>

      {/* 跑馬燈 */}
      <div className="bg-blue-700 text-white overflow-hidden rounded-full mx-6 md:mx-8 py-3 px-4 mt-[5px]">
        <div className="flex whitespace-nowrap animate-marquee">
          <div className="flex items-center gap-2 px-64">
            <span className="font-bold">注意 ! 🔥</span>
            <span>《給老師與學生的時間管理幫手》讓你先掌握時間、再掌握效率。</span>
          </div>
          <div className="flex items-center gap-2 px-4">
            <span className="font-bold">注意 ! 🔥</span>
            <span>《給老師與學生的時間管理幫手》讓你先掌握時間、再掌握效率。</span>
          </div>
        </div>
      </div>

      {/* 登入彈窗 */}
      {isLoginOpen && !user && (
        <div
          className="fixed inset-0 flex items-center justify-center z-50"
          onClick={() => setIsLoginOpen(false)}
        >
          <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div>
          <div
            className="relative z-50 w-[320px] p-6 rounded-[20px] bg-white/5 backdrop-blur-[10px] border border-white/40 shadow-[0_4px_30px_rgba(0,0,0,0.1)] ring-1 ring-white/10 text-white"
            onClick={(e) => e.stopPropagation()}
          >
            <p className="text-lg font-semibold text-center mb-4">
              請選擇您的登入方式
            </p>
            <div className="w-full mb-4 text-center">
              <button
                onClick={() => {
                    const redirect = encodeURIComponent(window.location.href);
                      window.location.href = `${API_BASE}/api/auth/login/google?redirect_uri=${redirect}`;
                    }}
                className="w-full bg-blue-600 text-white font-semibold py-2 px-4 rounded hover:bg-blue-700 transition"
              >
                <div className="flex flex-col items-center leading-tight">
                  <span className="text-base">使用 Google 登入</span>
                  <span className="text-xs text-gray-200 font-normal">
                    Sign in with Google
                  </span>
                </div>
              </button>
            </div>
            <div>
              <button
                onClick={handleEmailLogin}
                className="w-full border border-white text-white font-semibold py-2 px-4 rounded hover:bg-white hover:text-black transition"
              >
                <div className="flex flex-col items-center leading-tight">
                  <span className="text-base">使用 Email 登入 / 註冊</span>
                  <span className="text-xs text-gray-300 font-normal">
                    Sign in or register with Email
                  </span>
                </div>
              </button>
            </div>
          </div>
        </div>
      )}

      <style jsx>{`
        .animate-marquee {
          animation: marquee 15s linear infinite;
        }
        @keyframes marquee {
          0% {
            transform: translateX(100%);
          }
          100% {
            transform: translateX(-100%);
          }
        }
        .animate-slideDown {
          animation: slideDown 0.2s ease-out;
        }
        @keyframes slideDown {
          from {
            opacity: 0;
            transform: translateY(-10px);
          }
          to {
            opacity: 1;
            transform: translateY(0);
          }
        }
      `}</style>
    </>
  );
}
