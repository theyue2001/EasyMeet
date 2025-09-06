'use client';
import React, { useState, useEffect } from 'react';

export default function Intro({ children }) {
  const [introFinished, setIntroFinished] = useState(false);
  const [animateOut, setAnimateOut] = useState(false);

  useEffect(() => {
    const timer1 = setTimeout(() => setAnimateOut(true), 2000);
    const timer2 = setTimeout(() => setIntroFinished(true), 3200);

    return () => {
      clearTimeout(timer1);
      clearTimeout(timer2);
    };
  }, []);

  if (!introFinished) {
    return (
      <div
        className={`
          fixed inset-0 z-[9999] flex items-center justify-center 
          bg-gradient-to-br from-blue-800 via-blue-600 to-blue-500
          backdrop-blur-md transition-all duration-1000 ease-in-out
          ${animateOut ? 'opacity-0 md:scale-110 scale-105 blur-sm' : 'opacity-100 scale-100 blur-0'}
        `}
      >
        <h1 className="text-white text-5xl font-bold animate-fade-in text-[clamp(28px,9vw,56px)]">EasyMeet.</h1>
      </div>
    );
  }

  return <>{children}</>;
}
