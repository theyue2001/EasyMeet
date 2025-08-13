import LoginClient from '../../components/LoginClient';

export const metadata = {
  title: 'EasyMeet 登入',
  description: '使用 Email 或 Google 登入 EasyMeet，提升時間效率。',
  openGraph: {
    title: 'EasyMeet 登入',
    description: '使用 Email 或 Google 登入 EasyMeet，提升時間效率。',
  },
};

export default async function loginSSR() {
  return <LoginClient />;
}
