"use client";

import { useState } from "react";

export default function SelectPlatformClient({ clickedSlot }) {
  const [isPlatformSelectOpen, setIsPlatformSelectOpen] = useState(false);

  // 處理平台選擇
  const handlePlatformSelect = (platform) => {
    setIsPlatformSelectOpen(false);

    // 收件者 (用逗號分隔)
    const recipients = clickedSlot?.users?.join(",") || "";

    // 信件標題
    const subject = encodeURIComponent(`會議邀請 - ${platform}`);

    // 會議連結 (可依照實際需求產生)
    const meetingLink =
      platform === "Google Meet"
        ? "https://meet.google.com/abc-defg-hij" // TODO: 改成動態產生
        : "https://zoom.us/j/1234567890"; // TODO: 改成動態產生

    // 信件內文
    const body = encodeURIComponent(
      `大家好，\n\n我們將使用 ${platform} 開會。\n會議時間：${
        clickedSlot?.displayTime || "（尚未指定）"
      }\n會議連結：${meetingLink}\n\n請大家準時參加！`
    );

    // Gmail compose URL
    const gmailUrl = `https://mail.google.com/mail/?view=cm&fs=1&to=${recipients}&su=${subject}&body=${body}`;

    // 開啟 Gmail 頁面
    window.open(gmailUrl, "_blank");
  };

  return (
    <>
      {/* 觸發按鈕 */}
      <button
        onClick={() => setIsPlatformSelectOpen(true)}
        className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition"
      >
        通知參加者
      </button>

      {/* Modal */}
      {isPlatformSelectOpen && (
        <div className="fixed inset-0 flex items-center justify-center z-50">
          <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div>
          <div
            className="relative z-50 w-[320px] p-6 rounded-[20px] bg-white shadow-lg text-center"
            onClick={(e) => e.stopPropagation()}
          >
            <h2 className="text-lg font-semibold mb-4">選擇會議平台</h2>
            <div className="space-y-3">
              <button
                onClick={() => handlePlatformSelect("Google Meet")}
                className="w-full px-4 py-2 bg-green-500 text-white rounded hover:bg-green-600 transition"
              >
                Google Meet
              </button>
              <button
                onClick={() => handlePlatformSelect("Zoom")}
                className="w-full px-4 py-2 bg-blue-500 text-white rounded hover:bg-blue-600 transition"
              >
                Zoom
              </button>
            </div>
            <button
              onClick={() => setIsPlatformSelectOpen(false)}
              className="mt-4 px-4 py-2 border rounded text-gray-600 hover:bg-gray-100"
            >
              取消
            </button>
          </div>
        </div>
      )}
    </>
  );
}
