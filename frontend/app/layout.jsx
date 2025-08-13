import { GoogleOAuthProvider } from '@react-oauth/google'
import Intro from '../components/Intro';
import './globals.css'

export const metadata = {
  title: 'EasyMeet',
  description: 'Scheduling platform',
  icons: {
  icon: '/images/logo.png',
  }
}

export default function RootLayout({ children }) {
  return (
    // 設定 HTML 頁面的語系為英文
    <html lang="en">
      <body>
        <Intro>
          <GoogleOAuthProvider clientId="660321228640-4icgpd4f8q2q0bd7fnhf8hmgd5ut9ub7.apps.googleusercontent.com">
            {children}
          </GoogleOAuthProvider>
        </Intro>
      </body>
    </html>
  )
}
