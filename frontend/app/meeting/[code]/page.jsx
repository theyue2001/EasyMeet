'use client'
import React, { useState } from 'react';
import Intro from '../../../components/Intro';
import Header from '../../../components/Header';
import Meeting from '../../../components/Meeting';
import { useRouter } from 'next/navigation';

function MeetingPage({ code }) {
  const router = useRouter();

  return (
      <>
     <div
      className="fixed inset-0 -z-10 bg-cover bg-center"
      style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        {/* <Intro> */}
          <Header />
          <Meeting code={code} />
        {/* </Intro> */}
      </>
  );
}

export default MeetingPage;
