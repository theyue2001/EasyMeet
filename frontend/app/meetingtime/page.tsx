import Intro from '../../components/Intro';
import Header from '../../components/Header';
import GoogleCalendarSSR from '../../components/GoogleCalendarSSR';

function MyMeetingTime() {
  
  return (
    <>
     <div
      className="fixed inset-0 -z-10 bg-cover bg-center"
      style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        <div>
          <Intro>
            <Header />
            <GoogleCalendarSSR />
          </Intro>
        </div>
    </>
  );
}
export default MyMeetingTime;
