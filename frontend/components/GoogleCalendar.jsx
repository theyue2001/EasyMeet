import React, { useRef, useState, useEffect } from 'react';
import FullCalendar from '@fullcalendar/react';
import dayGridPlugin from '@fullcalendar/daygrid';
import timeGridPlugin from '@fullcalendar/timegrid';
import interactionPlugin from '@fullcalendar/interaction';
import dayjs from 'dayjs';
import { DndContext, closestCenter } from '@dnd-kit/core';
import { arrayMove, SortableContext, useSortable, verticalListSortingStrategy } from '@dnd-kit/sortable';
import { CSS } from '@dnd-kit/utilities';
import 'dayjs/locale/zh-tw';

const SortableMeeting = ({ meeting, listeners, handleDelete, onOpenDeleteModal }) => {
  const { attributes, setNodeRef, transform, transition, listeners: dragListeners } = useSortable({ id: meeting.code ,axis: 'y' });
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
        >
          ☰
        </div>
        <a href={`/meeting/${meeting.code}`} title={meeting.title} className="flex-1 truncate px-1">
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

const GoogleCalendarUI = () => {
  const [events, setEvents] = useState([]);
  const [status, setStatus] = useState('');
  const [user, setUser] = useState(null);
  const [categories, setCategories] = useState({});
  const calendarRef = useRef(null);
  const [myMeetings, setMyMeetings] = useState([]);
  const [otherMeetings, setOtherMeetings] = useState([]);
  const [activeId, setActiveId] = useState(null);
  const [isDeleteOpen, setIsDeleteOpen] = useState(false);
  const [deletingMeeting, setDeletingMeeting] = useState(null);

  useEffect(() => {
    if (!user) return;

     fetch('http://localhost:8080/api/meetings/my', {
      method: 'GET',
      credentials: 'include'
    })
    .then(res => {
        if (!res.ok) throw new Error('取得我的會議失敗');
        return res.json();
      })
      .then(data => setMyMeetings(data))
      .catch(err => console.error(err));

      fetch('http://localhost:8080/api/meetings/participated', {
      method: 'GET',
      credentials: 'include'
    })
      .then(res => {
        if (!res.ok) throw new Error('取得參加的會議失敗');
        return res.json();
      })
      .then(data => setOtherMeetings(data))
      .catch(err => console.error(err));
  }, [user]);

  useEffect(() => {
    fetch('http://localhost:8080/api/user-info', {
      method: 'GET',
      credentials: 'include'
    })
      .then(res => {
        if (res.status === 401) return null;
        if (!res.ok) throw new Error('取得使用者資訊失敗');
        return res.json();
      })
      .then(data => {
        if (data) {
          setUser(data);
          setCategories({ [data.name]: true, Tasks: true, 生日: true });
        }
      })
      .catch(err => console.error(err));
  }, []);

  const [selectedDate, setSelectedDate] = useState(dayjs().format('YYYY-MM-DD'));

  useEffect(() => {
  if (!user) {
    setStatus('請先登入，才可以取得行程');
    return;
  }

  setStatus('正在取得行程...');

  fetch('http://localhost:8080/api/calendar/events', {
    method: 'GET',
    credentials: 'include'
  })
    .then(async res => {
      const json = await res.json();
      console.log('行程 API 回應:', res.status, json);
      if (!res.ok) throw new Error(`取得行程失敗: ${res.status}`);
      return json;
    })
    .then(json => {
      // 同時支援 { data: { items: [...] } } 或 { items: [...] }
      const items = json.data?.items || json.items || [];
      const googleEvents = items.map(event => ({
        id: event.id,
        title: event.summary || '（無標題）',
        start: event.start.dateTime || event.start.date,
        end: event.end.dateTime || event.end.date,
        allDay: !event.start.dateTime,
        calendarName: event.organizer?.displayName || '未知類別'
      }));
      setEvents(googleEvents);
      setStatus('行程取得成功');
    })
    .catch(err => {
      console.error('取得行程失敗:', err);
      setStatus('取得行程失敗，請確認權限或重新登入');
    });
}, [user]);

  const filteredEvents = events.filter(event => categories[event.calendarName] !== false);

  const handleCategoryChange = (name) => {
    setCategories(prev => ({ ...prev, [name]: !prev[name] }));
  };

  const handleDragEnd_myMeetings = (event) => {
    const { active, over } = event;
    if (!over || active.id === over.id) return;
    const oldIndex = myMeetings.findIndex(m => m.code === active.id);
    const newIndex = myMeetings.findIndex(m => m.code === over.id);
    setMyMeetings(prev => arrayMove(prev, oldIndex, newIndex));
  };

  const handleDragEnd_otherMeetings = (event) => {
    const { active, over } = event;
    if (!over || active.id === over.id) return;
    const oldIndex = otherMeetings.findIndex(m => m.code === active.id);
    const newIndex = otherMeetings.findIndex(m => m.code === over.id);
    setOtherMeetings(prev => arrayMove(prev, oldIndex, newIndex));
  };

  return (
    <div className="flex h-screen p-4">
      <div className="w-72 mr-4 backdrop-blur-md bg-white/60 shadow-lg rounded-2xl p-6 border border-white/30">
        <h2 className="text-lg font-bold mb-4">日曆</h2>
        <div className="mb-6">
          <input
            type="date"
            value={selectedDate}
            onChange={(e) => setSelectedDate(e.target.value)}
            className="w-full p-2 border border-gray-300 rounded-xl bg-white bg-opacity-70 focus:outline-none"
          />
        </div>

        <div className="mb-4">
          <h3 className="text-sm font-semibold text-gray-700 mb-2">我的日曆</h3>
          {Object.keys(categories).map(name => (
            <label key={name} className="flex items-center space-x-2 text-sm mb-2">
              <input
                type="checkbox"
                checked={categories[name]}
                onChange={() => handleCategoryChange(name)}
                className="accent-blue-500"
              />
              <span>{name}</span>
            </label>
          ))}
        </div>

        <div className="border-t pt-4 border-white/40">
          <h3 className="text-sm font-semibold text-gray-700 mb-2">我的會議</h3>
          <DndContext collisionDetection={closestCenter} onDragEnd={handleDragEnd_myMeetings}>
            <SortableContext items={myMeetings.map(m => m.code)} strategy={verticalListSortingStrategy}>
              <ul className="text-sm space-y-1 max-h-40 overflow-y-auto">
                {myMeetings.length === 0 ? (
                  <li className="text-gray-500">尚未建立會議</li>
                ) : (
                  myMeetings.map(meeting => (
                    <SortableMeeting
                      key={meeting.code}
                      meeting={meeting}
                      listeners={{ onPointerDown: e => e.preventDefault() }}
                      onOpenDeleteModal={() => {
                        setDeletingMeeting(meeting);
                        setIsDeleteOpen(true);
                      }}
                      // handleDelete={handleDeleteMeeting}
                    />
                  ))
                )}
              </ul>
            </SortableContext>
          </DndContext>
        </div>
        <div className="border-t pt-4 border-white/40 mt-4">
        <h3 className="text-sm font-semibold text-gray-700 mb-2">我參與的會議</h3>
         <DndContext collisionDetection={closestCenter} onDragEnd={handleDragEnd_otherMeetings}>
            <SortableContext items={otherMeetings.map(m => m.code)} strategy={verticalListSortingStrategy}>
        <ul className="text-sm space-y-1 max-h-40 overflow-y-auto">
          {otherMeetings.length === 0 ? (
            <li className="text-gray-500">尚未參加其他會議</li>
          ) : (
            otherMeetings.map(meeting => (
            <SortableMeeting
                          key={meeting.code}
                          meeting={meeting}
                          listeners={{ onPointerDown: e => e.preventDefault() }}
                          onOpenDeleteModal={() => {
                            setDeletingMeeting(meeting);
                            setIsDeleteOpen(true);
                          }}
                          // handleDelete={handleDeleteMeeting}
                        />
                      ))
                    )}
                  </ul>
                </SortableContext>
              </DndContext>
          </div>          
      </div>
      
      <div className="flex-1 backdrop-blur-md bg-white/60 shadow-lg rounded-2xl p-6 border border-white/30 overflow-hidden">
        <h2 className="text-xl font-bold mb-2">Google Calendar 行程月曆</h2>
        {status !== '行程取得成功' && (
          <button
            onClick={() => {
              window.location.href = 'http://localhost:8080/oauth2/authorization/google';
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
              left: 'customPrev,customNext,customToday',
              center: 'title',
              right: 'customMonth,customWeek,customDay'
            }}
            customButtons={{
              customPrev: { text: '<', click: () => calendarRef.current.getApi().prev() },
              customNext: { text: '>', click: () => calendarRef.current.getApi().next() },
              customToday: { text: '今天', click: () => calendarRef.current.getApi().today() },
              customMonth: { text: '月', click: () => calendarRef.current.getApi().changeView('dayGridMonth') },
              customWeek: { text: '週', click: () => calendarRef.current.getApi().changeView('timeGridWeek') },
              customDay: { text: '日', click: () => calendarRef.current.getApi().changeView('timeGridDay') },
            }}
            slotMinTime="00:00:00"
            slotMaxTime="24:00:00"
            scrollTime="08:00:00"
            slotLabelFormat={{ hour: 'numeric', minute: '2-digit', hour12: true }}
            events={filteredEvents}
            nowIndicator={true}
            height="100%"
            eventClassNames={() => ['bg-blue-500', 'text-white', 'rounded-md', 'px-2', 'py-1', 'text-sm', 'border', 'border-blue-600']}
          />
        </div>
      </div>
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
              確定要刪除<br />
              <span className="text-blue-600 font-bold">{deletingMeeting.title}</span><br />
              這個會議嗎？
            </p>

            <div className="flex gap-2">
            <button
              onClick={() => {
                fetch(`http://localhost:8080/api/meetings/${deletingMeeting.code}`, {
                  method: 'DELETE',
                  credentials: 'include'
                })
                  .then(res => {
                    if (!res.ok) throw new Error('刪除會議失敗');
                    setMyMeetings(prev => prev.filter(m => m.code !== deletingMeeting.code));
                    setIsDeleteOpen(false);
                  })
                  .catch(err => {
                    console.error(err);
                    alert('刪除失敗，請稍後再試');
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
};

export default GoogleCalendarUI;
