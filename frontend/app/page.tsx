import HeaderSSR from '../components/HeaderSSR';
import HeroSplineSSR from '../components/HeroSplineSSR';

export const metadata = {
  title: 'EasyMeet',
  description: 'EasyMeet',
  icons: {
  icon: '/images/logo.png',
  }
}

export default function HomePage() {
  
  return (
    <>
      <div
        className="fixed inset-0 -z-10 bg-cover bg-center"
        style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        <HeaderSSR />
        <HeroSplineSSR />
    </>
  );
}
