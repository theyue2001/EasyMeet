import Intro from '../../components/Intro';
import GoogleCalendarSSR from '../../components/GoogleCalendarSSR';
import HeaderSSR from '../../components/HeaderSSR';

export const metadata = {
  title: 'EasyMeet 我的會議',
  description: '我的會議，GOOGLE CALENDAR。',
  openGraph: {
    title: 'EasyMeet 我的會議',
    description: '我的會議，GOOGLE CALENDAR。',
  },
};

function MyMeetingTime() {
  return (
    <>
        <div>
          <Intro>
            <HeaderSSR />
            <GoogleCalendarSSR />
          </Intro>
        </div>
    </>
  );
}
export default MyMeetingTime;
