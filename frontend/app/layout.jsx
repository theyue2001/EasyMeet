import { GoogleOAuthProvider } from '@react-oauth/google'
import './globals.css'

export default function RootLayout({ children }) {
  const noFlash = `
    (function () {
      try {
        var mq = window.matchMedia('(prefers-color-scheme: dark)');

        // 允許未來若你想手動覆蓋：localStorage.theme = 'light' | 'dark' | 'auto'
        var pref = localStorage.getItem('theme'); 

        function apply(isDark) {
          document.documentElement.classList.toggle('dark', isDark);
          // daisyUI 會讀取 data-theme
          document.documentElement.setAttribute('data-theme', isDark ? 'dark' : 'light');
        }

        function isDarkNow() {
          if (pref === 'dark') return true;
          if (pref === 'light') return false;
          return mq.matches; // auto: 跟隨系統
        }

        apply(isDarkNow());

        // 若「沒有手動覆蓋」，就即時跟隨系統變化
        function onChange() {
          if (pref === 'dark' || pref === 'light') return;
          apply(mq.matches);
        }
        if (mq.addEventListener) mq.addEventListener('change', onChange);
        else mq.addListener(onChange);

        // 跨分頁同步（可選）
        window.addEventListener('storage', function (e) {
          if (e.key === 'theme') { pref = localStorage.getItem('theme'); apply(isDarkNow()); }
        });
      } catch (e) {}
    })();
  `;

  return (
    <html lang="zh-Hant" suppressHydrationWarning>
      <head>
        {/* 這段很重要：避免載入時閃白 */}
          <meta name="color-scheme" content="light dark" />
          <script dangerouslySetInnerHTML={{ __html: noFlash }} />
      </head>
      <body>
        <GoogleOAuthProvider clientId="660321228640-4icgpd4f8q2q0bd7fnhf8hmgd5ut9ub7.apps.googleusercontent.com">
          {children}
        </GoogleOAuthProvider>
      </body>
    </html>
  );
}

export const metadata = {
  icons: {
    icon: '/images/logo.png',        // 瀏覽器分頁圖示
    apple: '/images/logo.png',       // iOS 主畫面捷徑
    shortcut: '/images/logo.png',    // 替代 icon
    other: { rel: 'mask-icon', url: '/images/logo.svg', color: '#0ea5e9' } // (可選) Safari pinned tab
  },
};
