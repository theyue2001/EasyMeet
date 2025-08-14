import Intro from '../../components/Intro';
import Header from '../../components/Header';
import CreateMeetingSSR from '../../components/CreateMeetingSSR';

export default function CreateMeetingPage() {

  return (
    <>
      {/* 背景圖層 */}
      <div
        className="fixed inset-0 -z-10 bg-cover bg-center"
        style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        <div>
          <Intro>
            <Header />
            <CreateMeetingSSR />
          </Intro>
        </div>
    </>
  );
}
