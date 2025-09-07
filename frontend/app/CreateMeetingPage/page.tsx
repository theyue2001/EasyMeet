import Intro from '../../components/Intro';
import CreateMeetingSSR from '../../components/CreateMeetingSSR';
import HeaderSSR from '../../components/HeaderSSR';

export const metadata = {
  title: 'EasyMeet 建立會議',
  description: '開始建立會議',
  openGraph: {
    title: 'EasyMeet 建立會議',
    description: '開始建立會議',
  },
};

export default function CreateMeetingPage() {
  return (
    <>
        <div>
          <Intro>
            <HeaderSSR />
            <CreateMeetingSSR />
          </Intro>
        </div>
    </>
  );
}
