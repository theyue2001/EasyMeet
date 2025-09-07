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
        <HeaderSSR />
        <HeroSplineSSR />
    </>
  );
}
