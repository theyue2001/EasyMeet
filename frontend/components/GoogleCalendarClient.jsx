// app/calendar/GoogleCalendarClient.jsx
"use client";

import FullCalendar from "@fullcalendar/react";
import dayGridPlugin from "@fullcalendar/daygrid";
import timeGridPlugin from "@fullcalendar/timegrid";
import interactionPlugin from "@fullcalendar/interaction";
import dayjs from "dayjs";
import "dayjs/locale/zh-tw";

import React, { useRef, useState, useEffect } from "react";
import { DndContext, closestCenter } from "@dnd-kit/core";
import { API_BASE, googleAuthUrl } from "../utils/api";
import {
  arrayMove,
  SortableContext,
  useSortable,
  verticalListSortingStrategy,
} from "@dnd-kit/sortable";
import { CSS } from "@dnd-kit/utilities";

dayjs.locale("zh-tw");

const SortableMeeting = ({ meeting, onOpenDeleteModal }) => {
  const {
    attributes,
    setNodeRef,
    transform,
    transition,
    listeners: dragListeners,
  } = useSortable({ id: meeting.code, axis: "y" });

  const style = {
    transform: CSS.Transform.toString(transform),
    transition,
  };

  return (
    <li ref={setNodeRef} style={style} {...attributes}>
      <div className="relative flex items-center justify-between p-3 w-full text-blue-600 font-bold border rounded-lg py-2 hover:bg-blue-600 hover:text-white">
        <div
          {...dragListeners}
          className="cursor-grab pr-2 text-gray-400 hover:text-blue-500"
          title="拖曳排序"
        >
          ☰
        </div>
        <a
          href={`/meeting/${meeting.code}`}
          title={meeting.title}
          className="flex-1 truncate px-1"
        >
          {meeting.title}
        </a>
        <button
          onClick={() => onOpenDeleteModal(meeting)}
          className="text-gray-400 hover:text-red-500 transition-all duration-200 text-xl leading-none active:scale-95"
          title="刪除會議"
        >
          <span className="text-xl leading-none font-light">−</span>
        </button>
      </div>
    </li>
  );
};

function SidebarContent({
  selectedDate,
  setSelectedDate,
  categories,
  handleCategoryChange,
  myMeetings,
  otherMeetings,
  handleDragEnd_myMeetings,
  handleDragEnd_otherMeetings,
  setDeletingMeeting,
  setIsDeleteOpen,
  isMobile = false,
  onClose,
  containerClass, 
}) {
  return (
    <div
      className={
        containerClass ??
        `${isMobile ? "glass-panel text-white" : "backdrop-blur-md bg-white/60"} rounded-2xl p-6`
      }
    >
      <div className="flex items-center justify-between mb-4">
        <h2 className={`text-lg font-bold ${isMobile ? "text-white" : "text-black"}`}>日曆</h2>
      </div>

      <div className="mb-6">
        <input
          type="date"
          value={selectedDate}
          onChange={(e) => setSelectedDate(e.target.value)}
          className="w-full p-2 border border-white/40 rounded-xl bg-white text-gray-900 focus:outline-none"
        />
      </div>

      <div className="mb-4">
        <h3 className={`text-sm font-semibold mb-2 ${isMobile ? "text-white/90" : "text-gray-700"}`}>
          我的日曆
        </h3>
        {Object.keys(categories).length === 0 ? (
          <p className={`text-sm ${isMobile ? "text-white/70" : "text-gray-500"}`}>尚未載入類別</p>
        ) : (
          Object.keys(categories).map((name) => (
            <label key={name} className="flex items-center space-x-2 text-sm mb-2">
              <input
                type="checkbox"
                checked={!!categories[name]}
                onChange={() => handleCategoryChange(name)}
                className="accent-blue-500"
              />
              <span className={`${isMobile ? "text-white/90" : ""}`}>{name}</span>
            </label>
          ))
        )}
      </div>

      {/* 我的會議 */}
      <div className="border-t pt-4 border-white/40">
        <h3 className={`text-sm font-semibold mb-2 ${isMobile ? "text-white/90" : "text-gray-700"}`}>
          我的會議
        </h3>
        <DndContext collisionDetection={closestCenter} onDragEnd={handleDragEnd_myMeetings}>
          <SortableContext items={myMeetings.map((m) => m.code)} strategy={verticalListSortingStrategy}>
            <ul className="text-sm space-y-1 max-h-40 overflow-y-auto">
              {myMeetings.length === 0 ? (
                <li className={`${isMobile ? "text-white/70" : "text-gray-500"}`}>尚未建立會議</li>
              ) : (
                myMeetings.map((meeting) => (
                  <SortableMeeting
                    key={meeting.code}
                    meeting={meeting}
                    onOpenDeleteModal={() => {
                      setDeletingMeeting(meeting);
                      setIsDeleteOpen(true);
                    }}
                  />
                ))
              )}
            </ul>
          </SortableContext>
        </DndContext>
      </div>

      {/* 我參與的會議 */}
      <div className="border-t pt-4 border-white/40 mt-4">
        <h3 className={`text-sm font-semibold mb-2 ${isMobile ? "text-white/90" : "text-gray-700"}`}>
          我參與的會議
        </h3>
        <DndContext collisionDetection={closestCenter} onDragEnd={handleDragEnd_otherMeetings}>
          <SortableContext items={otherMeetings.map((m) => m.code)} strategy={verticalListSortingStrategy}>
            <ul className="text-sm space-y-1 max-h-40 overflow-y-auto">
              {otherMeetings.length === 0 ? (
                <li className={`${isMobile ? "text-white/70" : "text-gray-500"}`}>尚未參加其他會議</li>
              ) : (
                otherMeetings.map((meeting) => (
                  <SortableMeeting
                    key={meeting.code}
                    meeting={meeting}
                    onOpenDeleteModal={() => {
                      setDeletingMeeting(meeting);
                      setIsDeleteOpen(true);
                    }}
                  />
                ))
              )}
            </ul>
          </SortableContext>
        </DndContext>
      </div>
    </div>
  );
}


export default function GoogleCalendarClient({ initialData }) {
  // --- 初始狀態（來自 SSR） ---
  const [user, setUser] = useState(initialData.user);
  const [myMeetings, setMyMeetings] = useState(initialData.myMeetings || []);
  const [otherMeetings, setOtherMeetings] = useState(
    initialData.otherMeetings || []
  );
  const [events, setEvents] = useState(initialData.events || []);
  const [categories, setCategories] = useState(initialData.categories || {});
  const [status, setStatus] = useState(initialData.status || "");
  const [selectedDate, setSelectedDate] = useState(dayjs().format("YYYY-MM-DD"));
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false);

  const calendarRef = useRef(null);

  // 刪除會議 modal 狀態
  const [isDeleteOpen, setIsDeleteOpen] = useState(false);
  const [deletingMeeting, setDeletingMeeting] = useState(null);

  // 若 SSR 沒有 user → 瀏覽器端取得
  useEffect(() => {
    if (user) return;
    const token = typeof window !== 'undefined' ? localStorage.getItem('jwt') : null;
    fetch(`${API_BASE}/api/auth/user-info`, {
      method: 'GET',
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    })
      .then((res) => {
        if (res.status === 401) return null;
        if (!res.ok) throw new Error("取得使用者資訊失敗");
        return res.json();
      })
      .then((data) => {
        if (data) {
          setUser(data);
          setCategories((prev) =>
            Object.keys(prev).length
              ? prev
              : { [data.name]: true, Tasks: true, 生日: true }
          );
        }
      })
      .catch((err) => console.error(err));
  }, [user]);

  // 有 user 後抓會議清單
  useEffect(() => {
    if (!user) {
      setStatus("請先登入，才可以取得行程");
      return;
    }

    const token = typeof window !== 'undefined' ? localStorage.getItem('jwt') : null;
    fetch(`${API_BASE}/api/meetings/my`, { method: 'GET', headers: token ? { Authorization: `Bearer ${token}` } : {} })
      .then((res) => {
        if (!res.ok) throw new Error("取得我的會議失敗");
        return res.json();
      })
      .then((data) => setMyMeetings(data))
      .catch((err) => console.error(err));

    fetch(`${API_BASE}/api/meetings/participated`, {
      method: 'GET',
      headers: token ? { Authorization: `Bearer ${token}` } : {},
    })
      .then((res) => {
        if (!res.ok) throw new Error("取得參加的會議失敗");
        return res.json();
      })
      .then((data) => setOtherMeetings(data))
      .catch((err) => console.error(err));
  }, [user]);

  // 有 user 後抓 Google Calendar 事件
  useEffect(() => {
    if (!user) return;

    setStatus("正在取得行程...");
    const token = typeof window !== 'undefined' ? localStorage.getItem('jwt') : null;
    fetch(`${API_BASE}/api/calendar/events`, { method: 'GET', headers: token ? { Authorization: `Bearer ${token}` } : {} })
      .then(async (res) => {
        const json = await res.json().catch(() => ({}));
        console.log("行程 API 回應:", res.status, json);
        if (!res.ok) throw new Error(`取得行程失敗: ${res.status}`);
        return json;
      })
      .then((json) => {
        const items = json.data?.items || json.items || [];
        const googleEvents = items.map((event) => ({
          id: event.id,
          title: event.summary || "（無標題）",
          start: event.start?.dateTime || event.start?.date,
          end: event.end?.dateTime || event.end?.date,
          allDay: !event.start?.dateTime,
          calendarName: event.organizer?.displayName || "未知類別",
        }));
        setEvents(googleEvents);
        setStatus("行程取得成功");
      })
      .catch((err) => {
        console.error("取得行程失敗:", err);
        setStatus("取得行程失敗，請確認權限或重新登入");
      });
  }, [user]);

  // 將 EasyMeet 會議加入事件列表
  useEffect(() => {
    const easyMeetEvents = [...myMeetings, ...otherMeetings]
      .map((m) => {
        const start = m.start || m.startDate || m.startTime || null;
        const end = m.end || m.endDate || m.endTime || null;
        return start && end
          ? {
              id: `EM-${m.code}`,
              title: `會議：${m.title || "（未命名會議）"}`,
              start,
              end,
              allDay: String(start).length === 10,
              calendarName: "EasyMeet",
            }
          : null;
      })
      .filter(Boolean);

    setEvents((prev) => {
      const others = prev.filter((e) => !String(e.id).startsWith("EM-"));
      return [...others, ...easyMeetEvents];
    });
  }, [myMeetings, otherMeetings]);

  // 過濾事件（依類別開關）
  const filteredEvents = events.filter(
    (event) => categories[event.calendarName] !== false
  );

  // 類別切換
  const handleCategoryChange = (name) => {
    setCategories((prev) => ({ ...prev, [name]: !prev[name] }));
  };

  // 拖曳排序：我的會議
  const handleDragEnd_myMeetings = (event) => {
    const { active, over } = event;
    if (!over || active.id === over.id) return;
    const oldIndex = myMeetings.findIndex((m) => m.code === active.id);
    const newIndex = myMeetings.findIndex((m) => m.code === over.id);
    setMyMeetings((prev) => arrayMove(prev, oldIndex, newIndex));
  };

  // 拖曳排序：我參與的會議
  const handleDragEnd_otherMeetings = (event) => {
    const { active, over } = event;
    if (!over || active.id === over.id) return;
    const oldIndex = otherMeetings.findIndex((m) => m.code === active.id);
    const newIndex = otherMeetings.findIndex((m) => m.code === over.id);
    setOtherMeetings((prev) => arrayMove(prev, oldIndex, newIndex));
  };

  // 日期選擇 → 導到對應日期
  useEffect(() => {
    const api = calendarRef.current?.getApi?.();
    if (api && selectedDate) {
      api.gotoDate(selectedDate);
    }
  }, [selectedDate]);

  // 視窗尺寸改變時讓 FullCalendar 重算
  useEffect(() => {
    const api = calendarRef.current?.getApi?.();
    const onResize = () => api?.updateSize();
    window.addEventListener("resize", onResize);
    onResize();
    return () => window.removeEventListener("resize", onResize);
  }, []);

  // 手機抽屜開/關後也重算（關閉時）
  useEffect(() => {
    if (!mobileSidebarOpen) {
      setTimeout(() => calendarRef.current?.getApi?.().updateSize(), 50);
    }
  }, [mobileSidebarOpen]);

  return (
    <div className="flex h-screen p-4 flex-col md:flex-row">
      {/* 桌機：左側欄 */}
      <div className="hidden md:block md:w-72 md:mr-4">
        <SidebarContent
          selectedDate={selectedDate}
          setSelectedDate={setSelectedDate}
          categories={categories}
          handleCategoryChange={handleCategoryChange}
          myMeetings={myMeetings}
          otherMeetings={otherMeetings}
          handleDragEnd_myMeetings={handleDragEnd_myMeetings}
          handleDragEnd_otherMeetings={handleDragEnd_otherMeetings}
          setDeletingMeeting={setDeletingMeeting}
          setIsDeleteOpen={setIsDeleteOpen}
        />
      </div>

      {/* 右側 FullCalendar */}
      <div className="relative flex-1 backdrop-blur-md bg-white/60 shadow-lg rounded-2xl p-6 border border-white/30 overflow-hidden">
        {/* 手機：打開抽屜用的浮動按鈕 */}
        <button
          onClick={() => setMobileSidebarOpen(true)}
          className="fixed bottom-4 left-4 z-40 md:hidden rounded-full px-4 py-2 bg-blue-600 text-white shadow-lg"
        >
          查看我的會議
        </button>

        <h2 className="text-xl font-bold mb-2">Google Calendar 行程月曆</h2>

        {status !== "行程取得成功" && (
          <button
            onClick={() => {
              window.location.href = googleAuthUrl(window.location.href);
            }}
            className="bg-blue-600 text-white font-bold py-2 px-4 rounded-md hover:bg-blue-700 transition mb-4"
          >
            授權 Google Calendar
          </button>
        )}

        <p className="mb-4 text-sm text-gray-600">{status}</p>

        <div className="rounded-xl overflow-hidden h-[calc(100vh-200px)]">
          <FullCalendar
            ref={calendarRef}
            themeSystem="standard"
            plugins={[dayGridPlugin, timeGridPlugin, interactionPlugin]}
            initialView="timeGridWeek"
            headerToolbar={{
              left: "customPrev,customNext,customToday",
              center: "title",
              right: "customMonth,customWeek,customDay",
            }}
            titleFormat={{ month: "numeric", day: "numeric" }}
            views={{
              timeGridWeek: { titleFormat: { month: "numeric", day: "numeric" } }, // 8/31 – 9/6
              timeGridDay:  { titleFormat: { month: "numeric", day: "numeric" } }, // 9/6
              dayGridMonth: { titleFormat: { month: "numeric" } },    
             }}
              customButtons={{
                customPrev: { text: "<", click: () => calendarRef.current.getApi().prev() },
                customNext: { text: ">", click: () => calendarRef.current.getApi().next() },
                customToday: { text: "今天", click: () => calendarRef.current.getApi().today() },
                customMonth: {
                text: "月",
                click: () => calendarRef.current.getApi().changeView("dayGridMonth"),
              },
              customWeek: {
                text: "週",
                click: () => calendarRef.current.getApi().changeView("timeGridWeek"),
              },
              customDay: {
                text: "日",
                click: () => calendarRef.current.getApi().changeView("timeGridDay"),
              },
            }}
            slotMinTime="00:00:00"
            slotMaxTime="24:00:00"
            scrollTime="08:00:00"
            slotLabelFormat={{ hour: "numeric", minute: "2-digit", hour12: true }}
            events={filteredEvents}
            nowIndicator={true}
            height="100%"
            eventClassNames={() => [
              "bg-blue-500",
              "text-white",
              "rounded-md",
              "px-2",
              "py-1",
              "text-sm",
              "border",
              "border-blue-600",
            ]}
          />
        </div>
      </div>

      {/* 手機：左欄抽屜 */}
      {mobileSidebarOpen && (
      <div
    className="fixed inset-0 flex items-center justify-center z-50 md:hidden"
    onClick={() => setMobileSidebarOpen(false)}
  >
    {/* 遮罩：和登入視窗一致 */}
    <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div>

    {/* 置中卡片：和登入視窗一致 */}
    <div
     className="relative z-50 w-[320px] p-6 rounded-[20px]
                 bg-white/5 backdrop-blur-[10px]
                 border border-white/40 shadow-[0_4px_30px_rgba(0,0,0,0.1)]
                 ring-1 ring-white/10 text-white"
      onClick={(e) => e.stopPropagation()}
    >
      <SidebarContent
      isMobile
        onClose={() => setMobileSidebarOpen(false)}
        selectedDate={selectedDate}
        setSelectedDate={setSelectedDate}
        categories={categories}
        handleCategoryChange={handleCategoryChange}
        myMeetings={myMeetings}
        otherMeetings={otherMeetings}
        handleDragEnd_myMeetings={handleDragEnd_myMeetings}
        handleDragEnd_otherMeetings={handleDragEnd_otherMeetings}
        setDeletingMeeting={setDeletingMeeting}
        setIsDeleteOpen={setIsDeleteOpen}
        containerClass="p-0 bg-transparent border-0 ring-0 shadow-none text-inherit"
      />
    </div>
  </div>
    )}


      {/* 刪除會議 Modal */}
      {isDeleteOpen && deletingMeeting && (
        <div
          className="fixed inset-0 flex items-center justify-center z-50"
          onClick={() => setIsDeleteOpen(false)}
        >
          <div className="absolute inset-0 bg-black bg-opacity-30 backdrop-blur-sm"></div>
          <div
            className="relative z-50 w-[320px] p-6 rounded-[20px] bg-white/5 backdrop-blur-[10px]
            border border-white/40 shadow-[0_4px_30px_rgba(0,0,0,0.1)] ring-1 ring-white/10 text-white"
            onClick={(e) => e.stopPropagation()}
          >
            <p className="text-lg font-semibold text-center mb-4">
              確定要刪除
              <br />
              <span className="text-blue-600 font-bold">{deletingMeeting.title}</span>
              <br />
              這個會議嗎？
            </p>

            <div className="flex gap-2">
              <button
                onClick={() => {
                  const token = typeof window !== 'undefined' ? localStorage.getItem('jwt') : null;
                  fetch(`${API_BASE}/api/meetings/${deletingMeeting.code}`, {
                    method: 'DELETE',
                    headers: token ? { Authorization: `Bearer ${token}` } : {},
                  })
                    .then((res) => {
                      if (!res.ok) throw new Error("刪除會議失敗");
                      setMyMeetings((prev) =>
                        prev.filter((m) => m.code !== deletingMeeting.code)
                      );
                      setIsDeleteOpen(false);
                    })
                    .catch((err) => {
                      console.error(err);
                      alert("刪除失敗，請稍後再試");
                    });
                }}
                className="flex-1 bg-blue-600 text-white font-semibold py-2 px-4 rounded hover:bg-blue-700 transition"
              >
                確定刪除
              </button>
              <button
                onClick={() => setIsDeleteOpen(false)}
                className="flex-1 border border-white text-white font-semibold py-2 px-4 rounded hover:bg-white hover:text-black transition"
              >
                取消
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
