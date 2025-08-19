import VerifyCodeClient from '../../components/VerifyCodeClient';

export const metadata = {
  title: 'EasyMeet 驗證碼登入',
  description: '請輸入驗證碼完成登入',
};

export default async function VerifyCodePage({ searchParams }) {
  const email = searchParams.email || '';

  return <VerifyCodeClient email={email} />;
}
