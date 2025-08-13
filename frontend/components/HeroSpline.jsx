'use client';
import React from 'react';
import { useRouter } from 'next/navigation'
import Spline from '@splinetool/react-spline';

const HeroSpline = () => {

  const router = useRouter();
  const handleGoCreateMeeting = () => router.replace('/CreateMeetingPage');

  return (
    <div className="relative w-full h-screen overflow-hidden">

      {/* 強制填滿整個畫面 */}
      <div className="absolute inset-0 z-10">
        <Spline
          scene="https://prod.spline.design/G8mStCfCikMolbFJ/scene.splinecode"
          className="!w-full !h-full"
        />
      </div>

      {/* 前景文字內容 */}
      <div className="relative z-20 flex items-center justify-start min-h-screen pl-15 sm:pl-15 md:pl-100 max-w-screen-lg mx-auto">
        <div className="flex flex-col items-start">
          <h1 className="text-3xl sm:text-5xl md:text-7xl font-bold text-black">
            EasyMeet.
          </h1>
          <p className="text-xl sm:text-2xl md:text-3xl font-medium mt-2 text-black">
            讓管理團隊時間不再困難
          </p>
          <p className="text-gray-600 mt-2 text-base sm:text-lg md:text-xl">
            Makes it easier to manage team time
          </p>

          <div className="mt-6 flex flex-col sm:flex-row sm:items-center gap-3 w-full sm:w-auto">
            <button
            onClick={handleGoCreateMeeting} 
            className="bg-blue-500 hover:bg-blue-600 text-white font-semibold py-3 px-8 rounded-full w-full sm:w-auto">
              建立會議
            </button>
            <button className="border border-blue-500 text-blue-600 font-semibold py-3 px-8 rounded-full hover:bg-blue-100 w-full sm:w-auto">
              諮詢AI助理
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};

export default HeroSpline;
