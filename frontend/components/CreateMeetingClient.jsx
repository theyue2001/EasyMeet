'use client';
import React, { useState } from 'react';
import { useRouter } from 'next/navigation';
import { API_BASE } from "../utils/api";

export default function CreateMeetingClient() {
  const router = useRouter();
  const [title, setTitle] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [startTime, setStartTime] = useState('08:00');
  const [endTime, setEndTime] = useState('22:00');
  const [interval, setInterval] = useState(60);
  const [invitees, setInvitees] = useState(['']);
  const [authToken, setAuthToken] = useState(undefined);

  const handleInviteeChange = (index, value) => {
    const updated = [...invitees];
    updated[index] = value;
    setInvitees(updated);
  };

  const handleAddInvitee = () => setInvitees([...invitees, '']);
  const handleRemoveInvitee = (index) => {
    const updated = invitees.filter((_, i) => i !== index);
    setInvitees(updated);
  };

  const handleSubmit = async () => {
    const start = new Date(`${startDate}T${startTime}`);
    const end = new Date(`${endDate}T${endTime}`);

    if (!title || !startDate || !endDate || !startTime || !endTime) {
      alert('請填寫所有欄位');
      return;
    }
    if (end < start) {
      alert('結束時間不能早於起始時間');
      return;
    }

    // 先從 sessionStorage 撈，沒有再用 localStorage
    const pick = (store, keys) => {
      if (!store) return null;
      for (const k of keys) {
        const v = store.getItem?.(k);
        if (v) return v;
      }
      return null;
    };

    const jwt = typeof window !== 'undefined'
      ? (pick(sessionStorage, ['jwt','token','access_token']) ??
        pick(localStorage,   ['jwt','token','access_token']))
      : null;

    // 如果有 token 就帶 Authorization，沒有就什麼都不加，讓 cookie 自己處理
    const authHeaders = jwt ? { Authorization: `Bearer ${jwt}` } : {};

    try {
      
      const res = await fetch(`${API_BASE}/api/meetings`, {
        method: 'POST',
        credentials: 'include', // 有 cookie 時會自動帶上
        headers: {
          'Content-Type': 'application/json',
          ...authHeaders,        // 沒 cookie（被封）時，用 Bearer 走
        },
        body: JSON.stringify({
          title,
          startDate,
          endDate,
          startTime,
          endTime,
          interval,
          invitedEmails: invitees.filter(e => e.trim() !== ''),
        }),
      });

      if (!res.ok) throw new Error(await res.text());
      const data = await res.json();

      // 邀請信也一併帶上同樣的認證資訊（視你的安全策略而定）
      await fetch(`${API_BASE}/api/meetings/invite`, {
        method: 'POST',
        credentials: 'include',
        headers: {
          'Content-Type': 'application/json',
          ...authHeaders,
        },
        body: JSON.stringify({
          meetingCode: data.code,
          meetingTitle: title,
          emails: invitees.filter(email => email.trim() !== ''),
        }),
      });

      router.replace(`/meeting/${data.code}`);
    } catch (error) {
      console.error('建立會議失敗', error);
      alert('建立會議時發生錯誤，請先確認是否登入或輸入是否有誤。');
    }
  };

  return (
    <div className="min-h-screen pt-10 pb-24 px-4">
      <div className="max-w-xl mx-auto space-y-6">
        <h1 className="text-3xl font-bold text-center mb-4">建立會議</h1>

        <input
          className="w-full p-3 rounded-lg border placeholder-gray-600 shadow"
          placeholder="會議名稱"
          name='name'
          value={title}
          onChange={e => setTitle(e.target.value)}
        />

        <div className="flex gap-4">
          <div className="flex-1">
            <label className="block text-sm mb-1">會議起始日期</label>
            <input
              type="date"
              className="w-full p-2 rounded border shadow"
              value={startDate}
              onChange={e => setStartDate(e.target.value)}
            />
          </div>
          <div className="flex-1">
            <label className="block text-sm mb-1">會議結束日期</label>
            <input
              type="date"
              className="w-full p-2 rounded border shadow"
              value={endDate}
              onChange={e => setEndDate(e.target.value)}
            />
          </div>
        </div>

        <div className="flex gap-4">
          <div className="flex-1">
            <label className="block text-sm mb-1">時間區段：從</label>
            <input
              type="time"
              className="w-full p-2 rounded border shadow"
              value={startTime}
              onChange={e => setStartTime(e.target.value)}
            />
          </div>
          <div className="flex-1">
            <label className="block text-sm mb-1">到</label>
            <input
              type="time"
              className="w-full p-2 rounded border shadow"
              value={endTime}
              onChange={e => setEndTime(e.target.value)}
            />
          </div>
        </div>

        <div>
          <label className="block text-sm mb-1">時間單位（分鐘）</label>
          <input
            type="number"
            className="w-full p-2 rounded border shadow"
            value={interval}
            onChange={e => setInterval(Number(e.target.value))}
          />
        </div>

        <div>
          <label className="block text-sm mb-1">邀請對象（Email）</label>
          {invitees.map((email, idx) => (
            <div key={idx} className="flex items-center gap-2 mb-2">
              <input
                type="email"
                name='email'
                className="w-full p-2 rounded border shadow"
                placeholder={`邀請對象 ${idx + 1}`}
                value={email}
                onChange={e => handleInviteeChange(idx, e.target.value)}
              />
              {invitees.length > 1 && (
                <button
                  type="button"
                  className="text-red-500 hover:text-red-700 text-xl"
                  onClick={() => handleRemoveInvitee(idx)}
                >
                  ×
                </button>
              )}
            </div>
          ))}
          <button
            type="button"
            className="text-sm text-blue-600 hover:underline"
            onClick={handleAddInvitee}
          >
            + 新增邀請對象
          </button>
        </div>

        <div className="mt-4 flex justify-center">
          <button
            className="bg-blue-600 hover:bg-blue-700 text-white text-lg font-semibold px-6 py-3 rounded-full shadow-lg"
            onClick={handleSubmit}
          >
            建立會議
          </button>
        </div>
      </div>
    </div>
  );
}
