'use client'
// import { _useParams, useRouter } from 'next/navigation';
import { useEffect, useState } from 'react';
import dayjs from 'dayjs';
import { API_BASE, googleAuthUrl } from "../utils/api";

export default function Meeting({ code, initialMeetingData }) {
  const [meetingData, setMeetingData] = useState(initialMeetingData);
  const [selectedSlots, setSelectedSlots] = useState([]);
  const [isDragging, setIsDragging] = useState(false);
  const [dragMode, setDragMode] = useState(null);
  const [slotCounts, setSlotCounts] = useState({});
  const [slotUsers, setSlotUsers] = useState({});
  const [maxCount, setMaxCount] = useState(0);
  const [isLoginOpen, setIsLoginOpen] = useState(false);
  const [clickedSlot, setClickedSlot] = useState(null);

  const [step, setStep] = useState("slotInfo");
  const [selectedPlatform, setSelectedPlatform] = useState(null);
  const [selectedHosts, setSelectedHosts] = useState([]);
  const [authToken, setAuthToken] = useState(undefined); // undefined=尚未初始化完成

  // 目前使用者與是否為建立者
  const [currentUser, setCurrentUser] = useState(null);
  const isOwner = currentUser && meetingData?.creatorEmail && currentUser.email === meetingData.creatorEmail;

  // 封鎖（紅色）狀態
  const [blocked, setBlocked] = useState(new Set());
  const [blockedDirty, setBlockedDirty] = useState(false);

  useEffect(() => {
    const hash = typeof window !== 'undefined' ? window.location.hash : '';
    let tokenInHash = null;
    if (hash && hash.includes('token=')) {
      tokenInHash = new URLSearchParams(hash.slice(1)).get('token');
      if (tokenInHash) {
        sessionStorage.setItem('jwt', tokenInHash);
        history.replaceState(null, '', window.location.pathname + window.location.search);
      }
    }
    const existing = typeof window !== 'undefined' ? sessionStorage.getItem('jwt') : null;
    setAuthToken(tokenInHash || existing || null);
  }, []);

  // 產 headers（有 token 才加 Authorization）
  const buildHeaders = (extra = {}) => {
    const h = { ...extra };
    if (authToken) h['Authorization'] = `Bearer ${authToken}`;
    return h;
  };

  // 取得統計
  const loadStatistics = () => {
    if (authToken === undefined) return; // 等 token 初始化
    fetch(`${API_BASE}/api/meetings/${code}/slot-stats`, {
      method: 'GET',
      credentials: 'include',
      headers: buildHeaders(),
    })
      .then(async (res) => {
        if (!res.ok) {
          if (res.status === 401) setIsLoginOpen(true);
          throw new Error(`${res.status} ${await res.text()}`);
        }
        return res.json();
      })
      .then(data => {
        setSlotCounts(data);
        const counts = Object.values(data).map(v => v.count);
        setMaxCount(Math.max(...counts, 1));
        const usersPerSlot = Object.fromEntries(
          Object.entries(data).map(([slot, info]) => [slot, info.users])
        );
        setSlotUsers(usersPerSlot);
      })
      .catch(err => console.error("取得統計資料失敗", err));
  };

  // 拿目前使用者（判斷是否為建立者）
  useEffect(() => {
    if (authToken === undefined) return;
    (async () => {
      try {
        const r = await fetch(`${API_BASE}/api/auth/user-info`, {
          method: 'GET',
          credentials: 'include',
          headers: buildHeaders(),
        });
        if (r.ok) setCurrentUser(await r.json());
      } catch (e) {
        console.error('取使用者失敗', e);
      }
    })();
  }, [authToken]);

  // 取得會議資訊（含 blockedSlots）
  useEffect(() => {
    if (!code || authToken === undefined) return;
    fetch(`${API_BASE}/api/meetings/${code}`, {
      method: 'GET',
      credentials: 'include',
      headers: buildHeaders(),
    })
      .then(async (res) => {
        if (!res.ok) throw new Error(`${res.status} ${await res.text()}`);
        return res.json();
      })
      .then(data => {
        setMeetingData(data);
        setBlocked(new Set(data.blockedSlots || [])); // 帶入紅格
        console.log("間格：", data.interval);
      })
      .catch(err => console.error(err));
  }, [code, authToken]);

  useEffect(() => {
    if (meetingData) loadStatistics();
  }, [meetingData]);

  // 勾/取消一般可選時段
  const updateSlot = (slot, mode) => {
    setSelectedSlots(prev => {
      if (mode === 'add' && !prev.includes(slot)) return [...prev, slot];
      if (mode === 'remove' && prev.includes(slot)) return prev.filter(s => s !== slot);
      return prev;
    });
  };

  // 封鎖/解鎖（雙擊用）
  const updateBlocked = (slot, mode) => {
    setBlocked(prev => {
      const ns = new Set(prev);
      if (mode === 'add') ns.add(slot);
      else if (mode === 'remove') ns.delete(slot);
      return ns;
    });
    setBlockedDirty(true);
    // 被封鎖就從個人選擇移除
    setSelectedSlots(prev => prev.filter(s => s !== slot));
  };

  // 單擊/拖曳：單擊＝選擇、拖曳連選；紅格不可點（建立者需雙擊解除）
  const handleMouseDown = (slot) => {
    if (blocked.has(slot)) return;
    const isSelected = selectedSlots.includes(slot);
    const mode = isSelected ? 'remove' : 'add';
    setDragMode(mode);
    setIsDragging(true);
    updateSlot(slot, mode);
  };

  const handleMouseEnter = (slot) => {
    if (!isDragging || !dragMode) return;
    if (blocked.has(slot)) return;
    updateSlot(slot, dragMode);
  };

  const handleMouseUp = () => {
    setIsDragging(false);
    setDragMode(null);
  };

  useEffect(() => {
    window.addEventListener('mouseup', handleMouseUp);
    return () => window.removeEventListener('mouseup', handleMouseUp);
  }, []);

  // 雙擊：只有建立者可以封鎖/解鎖
  const handleDoubleClick = (slot) => {
    if (!isOwner) return;
    const nowBlocked = blocked.has(slot);
    const mode = nowBlocked ? 'remove' : 'add';
    updateBlocked(slot, mode);
  };

  // 儲存封鎖時段
  const saveBlocked = async () => {
    if (!isOwner || authToken === undefined) return;
    try {
      const r = await fetch(`${API_BASE}/api/meetings/${code}/blocked-slots`, {
        method: 'POST',
        credentials: 'include',
        headers: buildHeaders({ 'Content-Type': 'application/json' }),
        body: JSON.stringify({ blockedSlots: Array.from(blocked) }),
      });
      if (!r.ok) throw new Error(`${r.status} ${await r.text()}`);
      setBlockedDirty(false);
      alert('已更新不可時段');
      loadStatistics();
    } catch (e) {
      console.error(e);
      alert('更新不可時段失敗：' + e.message);
    }
  };

  // 送出我的時段（自動排除紅格）
  const handleSubmit = () => {
    if (authToken === undefined) return;

    const filtered = selectedSlots.filter(s => !blocked.has(s));
    const dropped = selectedSlots.length - filtered.length;
    if (dropped > 0) {
      alert(`有 ${dropped} 個時段已被建立者標記為不可選，已自動移除。`);
    }

    fetch(`${API_BASE}/api/meetings/${code}/selections`, {
      method: 'POST',
      credentials: 'include',
      headers: buildHeaders({ 'Content-Type': 'application/json' }),
      body: JSON.stringify({ selectedSlots: filtered })
    })
      .then(async (res) => {
        if (!res.ok) throw new Error(`${res.status} ${await res.text()}`);
        return res.text();
      })
      .then(() => loadStatistics())
      .catch(err => console.error(err));
  };

  if (!meetingData) return ( 
    <div className="fixed inset-0 flex items-center justify-center z-50" onClick={() => setIsLoginOpen(false)}> 
      <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div> 
      <div className="relative z-50 w-[320px] p-6 rounded-[20px] bg-white/5 backdrop-blur-[10px] border border-white/40 shadow-[0_4px_30px_rgba(0,0,0,0.1)] ring-1 ring-white/10 text-white" onClick={(e) => e.stopPropagation()} > 
        <p className="text-lg font-semibold text-center mb-4">請選擇您的登入方式</p> 
        <div className="w-full mb-4 text-center"> 
          <button 
            onClick={() => window.location.href = googleAuthUrl(window.location.href)} 
            className="w-full bg-blue-600 text-white font-semibold py-2 px-4 rounded hover:bg-blue-700 transition" > 
            <div className="flex flex-col items-center leading-tight"> 
              <span className="text-base">使用 Google 登入</span> 
              <span className="text-xs text-gray-200 font-normal">Sign in with Google</span> 
            </div> 
          </button> 
        </div> 
        <div> 
          <button onClick={() => window.location.href = '/login'} 
            className="w-full border border-white text-white font-semibold py-2 px-4 rounded hover:bg-white hover:text-black transition" > 
            <div className="flex flex-col items-center leading-tight"> 
              <span className="text-base">使用 Email 登入 / 註冊</span> 
              <span className="text-xs text-gray-300 font-normal">Sign in or register with Email</span> 
            </div> 
          </button> 
        </div> 
      </div> 
    </div>
  );

  const grouped = (meetingData?.timeSlots ?? []).reduce((acc, slot) => {
    const d = dayjs(slot).format('YYYY-MM-DD');
    acc[d] = acc[d] || [];
    acc[d].push(slot);
    return acc;
  }, {});
  const dates = Object.keys(grouped).sort();

  return (
    <>
      <div className="flex flex-col justify-center pt-4">
        <p className="flex justify-center text-sm font-semibold text-gray-500">會議名稱</p>
        <h1 className="flex justify-center items-center text-3xl font-bold">EasyMeet</h1>
      </div>

      <div className="min-h-screen flex items-start justify-center gap-8 p-4">
        {/* 左側：時間選擇 */}
        <div className="overflow-auto border p-6 rounded-lg shadow-lg">
          <p className="font-semibold mb-4 text-center text-gray-600">拖曳滑鼠來「選擇」或「取消」時段</p>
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
              {grouped[dates[0]]?.map((_, rowIdx) => {
                const timeLabel = dayjs(grouped[dates[0]][rowIdx]).format('HH:mm');
                return (
                  <tr key={rowIdx}>
                    <td className="border px-2 py-1 text-xs bg-gray-50 text-right pr-3">{timeLabel}</td>
                    {dates.map(date => {
                      const slot = grouped[date][rowIdx];
                      const isSelected = selectedSlots.includes(slot);
                      const isBlocked = blocked.has(slot);

                      let cellClass = 'border select-none text-xs py-3 transition duration-100 ';
                      if (isBlocked) {
                        cellClass += isOwner
                          ? 'bg-red-500 text-white cursor-pointer'
                          : 'bg-red-500 text-white cursor-not-allowed';
                      } else {
                        cellClass += isSelected ? 'bg-green-500 text-white cursor-pointer'
                                                : 'bg-white hover:bg-green-100 cursor-pointer';
                      }

                      return (
                        <td
                          key={slot}
                          onMouseDown={() => handleMouseDown(slot)}
                          onMouseEnter={() => handleMouseEnter(slot)}
                          onDoubleClick={() => handleDoubleClick(slot)}
                          className={cellClass}
                          title={
                            isBlocked
                              ? (isOwner ? '已封鎖：雙擊可解除' : '此時段不可選')
                              : (isOwner ? '雙擊可封鎖' : '單擊選擇')
                          }
                        />
                      );
                    })}
                  </tr>
                );
              })}
            </tbody>
          </table>

          {/* 底部按鈕列：左邊儲存、右邊送出 */}
          <div className="mt-4 flex items-center justify-center gap-3">
            {isOwner && (
              <button
                onClick={saveBlocked}
                disabled={!blockedDirty}
                className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition"
                title={blockedDirty ? '送出更新' : '目前無變更'}
              >
                送出我的不合時段
              </button>
            )}
            <button
              onClick={handleSubmit}
              className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700 transition"
            >
              送出我的時段
            </button>
          </div>

          {/* 小字說明放最底下 */}
          <p className="mt-2 text-center text-xs text-gray-600">
            （單擊＝選擇可參加時段；雙擊＝封鎖/解除封鎖〈僅建立者〉）
          </p>
        </div>

        {/* 右側：統計區塊 */}
        <div className="overflow-auto border p-6 rounded-lg shadow-lg">
          <h2 className="font-semibold mb-4 text-center text-gray-600">統計</h2>
          <table className="table-fixed border-collapse text-xs">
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
              {grouped[dates[0]]?.map((_, rowIdx) => {
                const timeLabel = dayjs(grouped[dates[0]][rowIdx]).format('HH:mm');
                return (
                  <tr key={rowIdx}>
                    <td className="border px-2 py-1 text-right pr-3 bg-gray-50">{timeLabel}</td>
                    {dates.map(date => {
                      const slot = grouped[date][rowIdx];
                      const users = slotUsers[slot] || [];
                      const count = users.length;
                      const isBlocked = blocked.has(slot);

                      const bgColor = isBlocked
                        ? 'bg-red-200 text-red-900'
                        : (maxCount > 0
                            ? (count >= maxCount * 0.8 ? 'bg-green-500 text-white'
                              : count >= maxCount * 0.5 ? 'bg-green-300'
                              : count > 0 ? 'bg-green-100'
                              : 'bg-white')
                            : 'bg-white');

                      return (
                        <td
                          key={slot}
                          className={`border px-2 py-1 text-center cursor-pointer transition duration-100 ${bgColor}`}
                          onClick={() =>
                            (isBlocked || count >= 0) &&
                            (setClickedSlot({ slot, users, count, displayTime: `${dayjs(date).format('MMM D (ddd)')} ${timeLabel}` }), setStep("slotInfo"))
                          }
                          title={isBlocked ? '此時段已被封鎖' : undefined}
                        >
                          {isBlocked ? '🔒' : (count > 0 ? count : '')}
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

      {/* 彈窗 */}
      {clickedSlot && (
        <div className="fixed inset-0 flex items-center justify-center z-50" onClick={() => setClickedSlot(null)}>
          <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div>
          <div
            className="relative z-50 w-[360px] p-6 rounded-[20px] bg-white/5 backdrop-blur-[10px] 
              border border-white/40 shadow-lg ring-1 ring-white/10 text-blue-600 items-center text-center"
            onClick={(e) => e.stopPropagation()}
          >
            {step === "slotInfo" && (
              <>
                <h2 className="text-lg font-semibold mb-4">時段資訊</h2>
                <p className="text-gray-700 mb-2"><strong>時間：</strong>{clickedSlot.displayTime}</p>
                <p className="text-gray-700 mb-4"><strong>總人數：</strong>{clickedSlot.count}</p>
                <div className="mb-4">
                  <strong>參加者名單：</strong>
                  <ul className="list-none text-gray-600 text-center">
                    {clickedSlot.users.map((u, i) => <li key={i}>{u}</li>)}
                  </ul>
                </div>
                <div className="flex space-x-3 justify-center">
                  <button onClick={() => setClickedSlot(null)} className="px-4 py-2 bg-gray-400 text-white rounded hover:bg-blue-600">關閉</button>
                  <button onClick={() => setStep("selectPlatform")} className="px-4 py-2 bg-blue-600 text-white rounded hover:bg-blue-700">通知參加者</button>
                </div>
              </>
            )}

            {step === "selectPlatform" && (
              <>
                <h2 className="text-lg font-semibold mb-4 text-center">選擇會議平台</h2>
                <div className="flex flex-col gap-3">
                  {[
                    { name: "Google Meet", img: "https://www.gstatic.com/images/branding/product/1x/meet_2020q4_48dp.png" },
                    { name: "Zoom", img: "/images/zoom.webp" },
                    { name: "Microsoft Teams", img: "/images/teams.png" }
                  ].map((p) => (
                    <button
                      key={p.name}
                      onClick={() => { setSelectedPlatform(p.name); setStep("selectHost"); }}
                      className="w-full px-4 py-2 bg-white rounded hover:bg-blue-600 hover:text-white flex items-center"
                    >
                      <img src={p.img} alt={p.name} className="w-6 h-6 mr-3" />
                      <span>{p.name}</span>
                    </button>
                  ))}
                </div>
                <div className='absolute top-1 left-8 text-2xl'>
                  <button onClick={() => setStep("slotInfo")} className="mt-4 text-gray-600 hover:text-black">&lt;</button>
                </div>
              </>
            )}

            {step === "selectHost" && (
              <>
                <h2 className="text-lg font-semibold mb-4">選擇主持人</h2>
                <p className="text-sm text-gray-500 mb-2">平台：{selectedPlatform}</p>
                <div className="flex flex-col gap-2">
                  {clickedSlot.users.map((u, i) => (
                    <button
                      key={i}
                      onClick={() => {
                        if (selectedHosts.includes(u)) {
                          setSelectedHosts(selectedHosts.filter(h => h !== u));
                        } else {
                          setSelectedHosts([...selectedHosts, u]);
                        }
                      }}
                      className={`w-full px-4 py-2 rounded border text-left transition 
                      ${selectedHosts.includes(u) ? "bg-blue-600 text-white" : "bg-white hover:bg-gray-100"}`}
                    >
                      {u}
                    </button>
                  ))}
                </div>
                <div className="flex justify-center mt-4">
                  <div className='absolute top-1.5 left-8 text-2xl'>
                    <button onClick={() => setStep("selectPlatform")} className="mt-4 text-gray-600 hover:text-black">&lt;</button>
                  </div>
                  <button
                    onClick={async () => {
                      try {
                        if (authToken === undefined) return;

                        const startIso = dayjs(clickedSlot.slot).toISOString();
                        const endIso   = dayjs(clickedSlot.slot).add(meetingData.interval, "minute").toISOString();
                        let meetLink = null;

                        if (selectedPlatform === "Google Meet") {
                          const r = await fetch(`${API_BASE}/api/calendar/events`, {
                            method: "POST",
                            credentials: "include",
                            headers: buildHeaders({ "Content-Type": "application/json" }),
                            body: JSON.stringify({
                              title: meetingData.title,
                              start: startIso,
                              end: endIso,
                              emails: clickedSlot.users
                            })
                          });
                          if (!r.ok) throw new Error(`${r.status} ${await r.text()}`);
                          const data = await r.json();
                          meetLink = data.meetLink;
                        }

                        if (selectedPlatform === "Zoom") {
                          const r = await fetch(`${API_BASE}/api/zoom/meetings`, {
                            method: "POST",
                            credentials: "include",
                            headers: buildHeaders({ "Content-Type": "application/json" }),
                            body: JSON.stringify({
                              title: meetingData.title,
                              start: startIso,
                              end: endIso,
                              emails: clickedSlot.users,
                              invitedEmails: clickedSlot.users
                            })
                          });
                          if (!r.ok) throw new Error(`${r.status} ${await r.text()}`);
                          const data = await r.json();
                          meetLink = data.join_url;
                        }

                        if (selectedPlatform === "Microsoft Teams") {
                          const r = await fetch(`${API_BASE}/api/teams/meetings`, {
                            method: "POST",
                            credentials: "include",
                            headers: buildHeaders({ "Content-Type": "application/json" }),
                            body: JSON.stringify({
                              title: meetingData.title,
                              start: startIso,
                              end: endIso,
                              emails: clickedSlot.users
                            })
                          });
                          if (!r.ok) throw new Error(`${r.status} ${await r.text()}`);
                          const data = await r.json();
                          meetLink = data.joinUrl;
                        }

                        const n = await fetch(`${API_BASE}/api/meetings/${code}/notify`, {
                          method: "POST",
                          credentials: "include",
                          headers: buildHeaders({ "Content-Type": "application/json" }),
                          body: JSON.stringify({
                            host: selectedHosts.join(", "),
                            emails: clickedSlot.users,
                            meetingCode: code,
                            meetingTitle: meetingData.title,
                            platform: selectedPlatform,
                            startTime: startIso,
                            endTime: endIso,
                            startTimeText: clickedSlot.displayTime,
                            meetLink
                          })
                        });
                        if (!n.ok) {
                          if (n.status === 401) setIsLoginOpen(true);
                          throw new Error(`${n.status} ${await n.text()}`);
                        }

                        // alert("通知已發送！");
                        setClickedSlot(null);
                      } catch (e) {
                        console.error(e);
                        alert("發送失敗：" + e.message);
                      }
                    }}
                    disabled={selectedHosts.length === 0}
                    className="px-4 py-2 bg-blue-600 text-white rounded disabled:opacity-50"
                  >
                    確認並通知
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </>
  );
}
