import VerifyCodeClient from '../../components/VerifyCodeClient';

export const metadata = {
  title: 'EasyMeet 驗證碼登入',
  description: '請輸入驗證碼完成登入',
};

export default async function VerifyCodePage({ searchParams }) {
  // SSR 從網址參數取 email，作為初始資料傳給 client component
  const email = searchParams.email || '';

  return <VerifyCodeClient email={email} />;
}
