//'use client'
import Intro from '../../../components/Intro';
import MeetingSSR from '../../../components/MeetingSSR';
import HeaderSSR from '../../../components/HeaderSSR';

function MeetingPage({ params }) {
  return (
      <>
     <div
      className="fixed inset-0 -z-10 bg-cover bg-center"
      style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        <Intro>
          <HeaderSSR />
          <MeetingSSR params={params} />
        </Intro>
      </>
  );
}

export default MeetingPage;
