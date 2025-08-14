import { cookies } from 'next/headers';
import CreateMeetingCSR from './CreateMeetingClient';

export default async function CreateMeetingSSR() {
  const cookieStore = await cookies();
  const jwt = cookieStore.get('jwt')?.value || '';
  const email = cookieStore.get('email')?.value || '';

  return (
    <div>
      <CreateMeetingCSR initialToken={jwt} initialEmail={email} />
    </div>
  );
}
