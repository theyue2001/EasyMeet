package com.example.demo.dto;

import java.util.List;

public class ConfirmMeetingDTO {

    private String host; // 主持人
    private List<String> emails;
    private String meetingCode;
    private String meetingTitle;
    private String platform; // ✅ 新增：會議平台 (Google Meet / Zoom / Teams)
    private String startTime; // 開始時間
    private String endTime; // 結束時間
    private String meetLink;

    // Getters & Setters
    public List<String> getEmails() { return emails; }
    public void setEmails(List<String> emails) { this.emails = emails; }

    public String getMeetingCode() { return meetingCode; }
    public void setMeetingCode(String meetingCode) { this.meetingCode = meetingCode; }

    public String getMeetingTitle() { return meetingTitle; }
    public void setMeetingTitle(String meetingTitle) { this.meetingTitle = meetingTitle; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getMeetLink() { return meetLink; }
    public void setMeetLink(String meetLink) { this.meetLink = meetLink; }
}
