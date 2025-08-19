import React, { useState, useEffect } from 'react'
import Intro from '../../components/Intro'
import AiSpline from '../../components/AiSpline'
import HeaderSSR from '../../components/HeaderSSR'

export const metadata = {
  title: 'EasyMeet AI協助排程',
  description: 'AI協助排程，讓建立會議更輕鬆',
  openGraph: {
    title: 'EasyMeet AI協助排程',
    description: 'AI協助排程，讓建立會議更輕鬆',
  },
};

export default function AiSchedulingPage() {
  return (
    <>
      <div
        className="fixed inset-0 -z-10 bg-cover bg-center"
        style={{ backgroundImage: 'url(/images/bg.png)' }}
      />
        <Intro>
          <HeaderSSR />
          <AiSpline />
        </Intro>
    </>
  )
}
