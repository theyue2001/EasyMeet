import { useParams } from 'next/navigation';
import { useEffect, useState } from 'react';
import dayjs from 'dayjs';

export default function Meeting() {
  const { code } = useParams();
  const [meetingData, setMeetingData] = useState(null);
  const [selectedSlots, setSelectedSlots] = useState([]);
  const [isDragging, setIsDragging] = useState(false);
  const [dragMode, setDragMode] = useState(null); // 'add' or 'remove'
  const [slotCounts, setSlotCounts] = useState({});
  const [maxCount, setMaxCount] = useState(0);
  const [isLoginOpen, setIsLoginOpen] = useState(false);

  // 載入會議資料
  useEffect(() => {

  fetch(`http://localhost:8080/api/meetings/${code}`, {
    method: 'GET',
    credentials: 'include',
  })
    .then(res => {
      if (res.status === 401) {
        console.warn("401 未授權，顯示登入彈窗");
        setTimeout(() => setIsLoginOpen(true), 0); // 加這行確保能顯示
        throw new Error("未授權");
      }
      if (!res.ok) throw new Error("載入失敗");
      return res.json();
    })
    .then(data => setMeetingData(data))
    .catch(err => {
      console.error("取得會議資料失敗：", err);
      if (err.message !== "未授權") {
        alert("找不到該會議，請確認連結是否正確");
      }
    });
}, [code]);

  // 載入統計資料
  const loadStatistics = () => {
  fetch(`http://localhost:8080/api/meetings/${code}/slot-stats`, {
    method: 'GET',
    credentials: 'include',
  })
    .then(res => {
      if (!res.ok) throw new Error("統計資料取得失敗");
      return res.json();
    })
    .then(data => {
      setSlotCounts(data);
      // 計算最大數
      const counts = Object.values(data).map(v => v.count);
      setMaxCount(Math.max(...counts, 1));
    })
    .catch(err => {
      console.error("取得統計資料失敗", err);
    });
};

  useEffect(() => {
    if (meetingData) loadStatistics();
  }, [meetingData]);

  // 滑鼠拖曳選取
  const handleMouseDown = (slot) => {
    const isSelected = selectedSlots.includes(slot);
    const mode = isSelected ? 'remove' : 'add';
    setDragMode(mode);
    setIsDragging(true);
    updateSlot(slot, mode);
  };

  const handleMouseEnter = (slot) => {
    if (isDragging && dragMode) {
      updateSlot(slot, dragMode);
    }
  };

  const handleMouseUp = () => {
    setIsDragging(false);
    setDragMode(null);
  };

  useEffect(() => {
    window.addEventListener('mouseup', handleMouseUp);
    return () => window.removeEventListener('mouseup', handleMouseUp);
  }, []);

  const updateSlot = (slot, mode) => {
    setSelectedSlots(prev => {
      if (mode === 'add' && !prev.includes(slot)) {
        return [...prev, slot];
      } else if (mode === 'remove' && prev.includes(slot)) {
        return prev.filter(s => s !== slot);
      }
      return prev;
    });
  };

  // 提交選擇
  const handleSubmit = () => {
  fetch(`http://localhost:8080/api/meetings/${code}/selections`, {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      selectedSlots
    })
  })
    .then(res => {
      if (!res.ok) throw new Error("提交失敗");
      return res.text(); // 或 .json() 如果有內容
    })
    .then(() => {
      loadStatistics(); // ✅ 直接更新統計資料
    })
    .catch(err => {
      console.error(err);
    });
};

  if (!meetingData ) return (
    <div className="fixed inset-0 flex items-center justify-center z-50" onClick={() => setIsLoginOpen(false)}>
      <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div>
      <div
        className="relative z-50 w-[320px] p-6 rounded-[20px] bg-white/5 backdrop-blur-[10px]
        border border-white/40 shadow-[0_4px_30px_rgba(0,0,0,0.1)] ring-1 ring-white/10 text-white"
        onClick={(e) => e.stopPropagation()}
      >
        <p className="text-lg font-semibold text-center mb-4">請選擇您的登入方式</p>
        <div className="w-full mb-4 text-center">
          <button
            onClick={() => window.location.href = 'http://localhost:8080/oauth2/authorization/google'}
            className="w-full bg-blue-600 text-white font-semibold py-2 px-4 rounded hover:bg-blue-700 transition"
          >
            <div className="flex flex-col items-center leading-tight">
              <span className="text-base">使用 Google 登入</span>
              <span className="text-xs text-gray-200 font-normal">Sign in with Google</span>
            </div>
          </button>
        </div>
        <div>
          <button
            onClick={() => window.location.href = '/login'}
            className="w-full border border-white text-white font-semibold py-2 px-4 rounded hover:bg-white hover:text-black transition "
          >
            <div className="flex flex-col items-center leading-tight">
              <span className="text-base">使用 Email 登入 / 註冊</span>
              <span className="text-xs text-gray-300 font-normal">Sign in or register with Email</span>
            </div>
          </button>
        </div>
      </div>
    </div>
  );

  const grouped = meetingData.timeSlots.reduce((acc, slot) => {
    const d = dayjs(slot).format('YYYY-MM-DD');
    acc[d] = acc[d] || [];
    acc[d].push(slot);
    return acc;
  }, {});
  const dates = Object.keys(grouped).sort();

  return (
    <>
      <div className="text-center mt-8 mb-2 text-sm text-gray-600">會議名稱</div>
      <h1 className="text-2xl font-bold mb-6 text-center">{meetingData.title}</h1>

      <div className="min-h-screen flex items-start justify-center gap-8 p-4">
        {/* 左側：時間選擇 */}
        <div className="overflow-auto border p-6 rounded-lg shadow-lg">
          <p className="font-semibold mb-4 text-center text-gray-600">拖曳滑鼠來「選擇」或「取消」時段</p>
          <div className="inline-block">
            <table className="table-fixed border-collapse">
              <thead>
                <tr>
                  <th className="border px-2 py-1 w-24 bg-gray-100">時間</th>
                  {dates.map(date => (
                    <th key={date} className="border px-2 py-1 bg-gray-100 text-sm">
                      {dayjs(date).format('MMM D (ddd)')}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {grouped[dates[0]].map((_, rowIdx) => {
                  const timeLabel = dayjs(grouped[dates[0]][rowIdx]).format('HH:mm');
                  return (
                    <tr key={rowIdx}>
                      <td className="border px-2 py-1 text-xs bg-gray-50 text-right pr-3">{timeLabel}</td>
                      {dates.map(date => {
                        const slot = grouped[date][rowIdx];
                        const isSelected = selectedSlots.includes(slot);
                        return (
                          <td
                            key={slot}
                            onMouseDown={() => handleMouseDown(slot)}
                            onMouseEnter={() => handleMouseEnter(slot)}
                            className={`border cursor-pointer select-none text-xs py-3 transition duration-100 ${
                              isSelected
                                ? 'bg-green-500 text-white'
                                : 'bg-white hover:bg-green-100'
                            }`}
                          />
                        );
                      })}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          {/* 提交按鈕 */}
          <div className="text-center mt-4">
            <button
              onClick={handleSubmit}
              className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition"
            >
              送出我的時段
            </button>
          </div>
        </div>

        {/* 右側：統計區塊 */}
        <div className="overflow-auto border p-6 rounded-lg shadow-lg">
          <h2 className="font-semibold mb-4 text-center text-gray-600">大家可參加的時間</h2>
          <table className="table-fixed border-collapse">
            <thead>
              <tr>
                <th className="border px-2 py-1 w-24 bg-gray-100">時間</th>
                {dates.map(date => (
                  <th key={date} className="border px-2 py-1 bg-gray-100 text-sm">
                    {dayjs(date).format('MMM D (ddd)')}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {grouped[dates[0]].map((_, rowIdx) => {
                const timeLabel = dayjs(grouped[dates[0]][rowIdx]).format('HH:mm');
                return (
                  <tr key={rowIdx}>
                    <td className="border px-2 py-1 text-xs bg-gray-50 text-right pr-3">{timeLabel}</td>
                    {dates.map(date => {
                      const slot = grouped[date][rowIdx]; // ✅ 這行必須加
                      if (!slot) return <td key={date}></td>;
                      const slotData = slotCounts[slot] || { count: 0, users: [] };
                      const count = slotData.count;
                      const users = slotData.users;

                      const bgColor =
                        maxCount > 0
                          ? count >= maxCount * 0.8
                            ? 'bg-green-500 text-white'
                            : count >= maxCount * 0.5
                            ? 'bg-green-300'
                            : count > 0
                            ? 'bg-green-100'
                            : 'bg-white'
                          : 'bg-white';

                      return (
                        <td
                          key={slot}
                          className={`border text-xs py-3 text-center ${bgColor}`}
                          title={users.length > 0 ? users.join(', ') : ''}
                        >
                          {count > 0 ? count : ''}
                        </td>
                      );
                    })}
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>
          {/* 登入彈窗 */}
          {isLoginOpen && (
            <div className="fixed inset-0 flex items-center justify-center z-50" onClick={() => setIsLoginOpen(false)}>
              <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div>
              <div
                className="relative z-50 w-[320px] p-6 rounded-[20px] bg-white/5 backdrop-blur-[10px]
                border border-white/40 shadow-[0_4px_30px_rgba(0,0,0,0.1)] ring-1 ring-white/10 text-white"
                onClick={(e) => e.stopPropagation()}
              >
                <p className="text-lg font-semibold text-center mb-4">請選擇您的登入方式</p>
                <div className="w-full mb-4 text-center">
                  <button
                    onClick={() => window.location.href = 'http://localhost:8080/oauth2/authorization/google'}
                    className="w-full bg-blue-600 text-white font-semibold py-2 px-4 rounded hover:bg-blue-700 transition"
                  >
                     <div className="flex flex-col items-center leading-tight">
                      <span className="text-base">使用 Google 登入</span>
                      <span className="text-xs text-gray-200 font-normal">Sign in with Google</span>
                    </div>
                  </button>
                </div>
                <div>
                  <button
                    onClick={() => window.location.href = '/login'}
                    className="w-full border border-white text-white font-semibold py-2 px-4 rounded hover:bg-white hover:text-black transition "
                  >
                    <div className="flex flex-col items-center leading-tight">
                      <span className="text-base">使用 Email 登入 / 註冊</span>
                      <span className="text-xs text-gray-300 font-normal">Sign in or register with Email</span>
                    </div>
                  </button>
                </div>
              </div>
            </div>
          )}
    </>
  );
}

