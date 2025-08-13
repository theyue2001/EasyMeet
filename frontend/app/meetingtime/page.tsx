'use client';
import React, { useState, useEffect } from 'react';
import Intro from '../../components/Intro';
import Header from '../../components/Header';
import GoogleCalendar from '../../components/GoogleCalendar';
import axios from 'axios';
import { useRouter } from 'next/navigation'

function MyMeetingTime() {
  const [introFinished, setIntroFinished] = useState(false);
  const [events, setEvents] = useState([]);
  const [status, setStatus] = useState('');
  const router = useRouter();

  useEffect(() => {
    if (introFinished) {
      const params = new URLSearchParams(window.location.search);
      const tokenFromUrl = params.get('token');
      const localToken = localStorage.getItem('calendarToken');

      if (tokenFromUrl) {
        localStorage.setItem('calendarToken', tokenFromUrl);
        router.replace('/meetingtime')
        fetchEvents(tokenFromUrl);
      } else if (localToken) {
        fetchEvents(localToken);
      }
    }
  }, [introFinished]);

  const fetchEvents = async (accessToken) => {
    try {
      const res = await axios.get('https://www.googleapis.com/calendar/v3/calendars/primary/events', {
        headers: {
          Authorization: `Bearer ${accessToken}`,
        },
        params: {
          maxResults: 10,
          orderBy: 'startTime',
          singleEvents: true,
          timeMin: new Date().toISOString(),
        },
      });
      setEvents(res.data.items);
      setStatus(`✅ 共取得 ${res.data.items.length} 筆事件`);
    } catch (err) {
      console.error('❌ Calendar API 呼叫失敗', err);
      setStatus('取得日曆事件失敗，請重新登入授權');
    }
  };

  return (
      <>
     <div
      className="fixed inset-0 -z-10 bg-cover bg-center"
      style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        <div>
          {/* <Intro > */}
            <Header />
            <GoogleCalendar />
          {/* </Intro> */}
        </div>
    </>
  );
}

export default MyMeetingTime;
