'use client';
import React, { useState, useEffect, useRef } from 'react';
import { useRouter } from 'next/navigation';

function Header() {
  const [introFinished, setIntroFinished] = useState(true); // 暫時先跳過 Intro
  const [user, setUser] = useState(null);
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [isLoginOpen, setIsLoginOpen] = useState(false);
  const menuRef = useRef(null);
  const router = useRouter();

useEffect(() => {
  fetch('http://localhost:8080/api/user-info', {
    method: 'GET',
    credentials: 'include',
  })
    .then(res => {
      if (res.status === 401) {
        // Token 無效
        localStorage.removeItem('jwt');
        setUser(null);
        console.warn("⚠️ JWT token expired or invalid");
        return null;
      }
      return res.json();
    })
    .then(data => {
      console.log("👤 User Info from API:", data);
      if (data) {
        setUser(data);
        localStorage.setItem("email", data.email);
      }
    })
    .catch(err => {
      console.error("❌ Fetch error:", err);
    });
}, []);

  const handleGoHome = () => router.replace('/');
  const handleGoMyMeetingTime = () => router.replace('/meetingtime');
  const handleGoCreateMeeting = () => router.replace('/CreateMeetingPage');
  const handleGoAiScheduling = () => router.replace('/AiSchedulingPage');
  const handleLogout = () => {
    fetch('http://localhost:8080/api/logout', {
    method: 'POST',
    credentials: 'include', // 傳 cookie 給後端清除
  })
  .then(() => {
    setUser(null);
    router.replace('/');
  });
    localStorage.removeItem('calendarToken');
    setUser(null);
    router.replace('/');
  };
  const handleEmailLogin = () => {
  setIsLoginOpen(false); // 可選，關掉彈窗
  router.replace('/Login'); // 使用 Next.js 的 router
};

  useEffect(() => {
    function handleClickOutside(event) {
      if (menuRef.current && !menuRef.current.contains(event.target)) {
        setIsMenuOpen(false);
      }
    }
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  return (
    <>
      {introFinished && (
        <div className="w-full">
          {/* Header */}
          <div className="flex items-center justify-between py-4 px-6 md:px-10">
            <button onClick={handleGoHome} className="text-2xl md:text-3xl font-bold">
              EasyMeet.
            </button>

            {/* 📱 漢堡按鈕 */}
            <button
              className="md:hidden text-3xl"
              onClick={() => setIsMenuOpen(!isMenuOpen)}
            >
              ☰
            </button>

            {/* 導覽選單 */}
            <div className={`flex-col md:flex md:flex-row md:items-center space-y-4 md:space-y-0 md:space-x-6 text-black font-medium ${isMenuOpen ? 'flex' : 'hidden'} md:flex`}>
              <button onClick={handleGoMyMeetingTime} className="hover:text-blue-600">我的會議</button>
              <button onClick={handleGoAiScheduling} className="hover:text-blue-600">AI 協助排程</button>
              <button onClick={handleGoCreateMeeting} className="text-blue-700 font-bold hover:text-blue-600">建立會議</button>

              {user ? (
                <div className="relative" ref={menuRef}>
                  <img
                    src={user.picture}
                    alt="avatar"
                    className="w-8 h-8 rounded-full border-2 border-blue-600 cursor-pointer"
                    onClick={() => setIsMenuOpen(!isMenuOpen)}
                  />
                  {isMenuOpen && (
                    <div className="absolute right-0 mt-3 w-72 bg-white/10 backdrop-blur-md rounded-xl p-4 text-white z-50">
                      <div className="flex items-center mb-4 space-x-3">
                        <img src={user.picture} alt="avatar" className="w-10 h-10 rounded-full" />
                        <div>
                          <div className="font-semibold">{user.name || '使用者'}</div>
                          <div className="text-xs">{user.email}</div>
                        </div>
                      </div>

                      <div className="flex flex-col space-y-2">
                        <button
                          onClick={() => window.location.href = 'http://localhost:8080/oauth2/authorization/google?prompt=select_account&include_granted_scopes=false'}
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
                <button onClick={() => setIsLoginOpen(true)} className="text-blue-700 font-bold">
                  登入 / 註冊
                </button>
              )}
            </div>
          </div>

          {/* 跑馬燈 */}
         <div className="bg-blue-700 text-white overflow-hidden rounded-full mx-6 md:mx-8 py-3 px-4">
          <div className="flex whitespace-nowrap animate-marquee">
            {/* 文字內容重複兩次，讓它循環 */}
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
            <div className="fixed inset-0 flex items-center justify-center z-50" onClick={() => setIsLoginOpen(false)}>
              <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div>
              <div
                className="relative z-50 w-[320px] p-6 rounded-[20px] bg-white/5 backdrop-blur-[10px]
                border border-white/40 shadow-[0_4px_30px_rgba(0,0,0,0.1)] ring-1 ring-white/10 text-white"
                onClick={(e) => e.stopPropagation()}
              >
                <p className="text-lg font-semibold text-center mb-4">請選擇您的登入方式</p>
                <div className="w-full mb-4 text-center">
                  <button
                    onClick={() => window.location.href = 'http://localhost:8080/oauth2/authorization/google'}
                    className="w-full bg-blue-600 text-white font-semibold py-2 px-4 rounded hover:bg-blue-700 transition"
                  >
                     <div className="flex flex-col items-center leading-tight">
                      <span className="text-base">使用 Google 登入</span>
                      <span className="text-xs text-gray-200 font-normal">Sign in with Google</span>
                    </div>
                  </button>
                </div>
                <div>
                  <button
                    onClick={handleEmailLogin}
                    className="w-full border border-white text-white font-semibold py-2 px-4 rounded hover:bg-white hover:text-black transition "
                  >
                    <div className="flex flex-col items-center leading-tight">
                      <span className="text-base">使用 Email 登入 / 註冊</span>
                      <span className="text-xs text-gray-300 font-normal">Sign in or register with Email</span>
                    </div>
                  </button>
                </div>
              </div>
            </div>
          )}
        </div>
      )}
    </>
  );
}

export default Header;
