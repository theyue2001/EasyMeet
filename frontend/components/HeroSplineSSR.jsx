import Spline from '@splinetool/react-spline';


export default function HeroSpline() {
  return (
    <div className="relative w-full h-screen overflow-hidden">

      <div className="absolute inset-0 z-10">
        <Spline
          scene="https://prod.spline.design/G8mStCfCikMolbFJ/scene.splinecode"
          className="!w-full !h-full"
        />
      </div>

      {/* 前景文字 */}
      <div className="relative z-20 flex items-center min-h-screen">
        {/* 用容器控制整體左右邊距：手機不會太擠，桌機能拉開 */}
        <div className="mx-auto w-full max-w-screen-xl px-4 sm:px-6 lg:px-10">
          <div className="flex flex-col items-start">
            <h1 className="font-bold text-black text-[clamp(28px,6vw,64px)]">
              EasyMeet.
            </h1>
            <p className="mt-2 font-medium text-black text-[clamp(16px,3.2vw,28px)]">
              讓管理團隊時間不再困難
            </p>
            <p className="mt-2 text-gray-600 text-[clamp(14px,2.8vw,20px)]">
              Makes it easier to manage team time
            </p>

            <div className="mt-6 flex flex-wrap items-center gap-3">
              <a
                href="/CreateMeetingPage"
                className="inline-flex items-center justify-center rounded-full bg-blue-500 hover:bg-blue-600
                           text-white font-semibold
                           text-[clamp(14px,3.2vw,18px)]
                           px-[clamp(16px,4.5vw,32px)]
                           py-[clamp(10px,2.8vw,14px)]
                           max-w-[85vw]"
              >
                建立會議
              </a>

              <button
                className="inline-flex items-center justify-center rounded-full border border-blue-500 text-blue-600 hover:bg-blue-100
                           font-semibold
                           text-[clamp(14px,3.2vw,18px)]
                           px-[clamp(16px,4.5vw,32px)]
                           py-[clamp(10px,2.8vw,14px)]
                           max-w-[85vw]"
              >
                諮詢AI助理
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
