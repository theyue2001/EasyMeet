package com.example.demo.dto;

import java.util.List;
import java.util.Set;
import java.util.HashSet;

public class MeetingDTO {
    private String title;
    private String startDate;
    private String endDate;
    private String startTime;
    private String endTime;

    // ✅ 改成 Integer，避免沒傳時變 0
    private Integer interval;

    private List<String> invitees;
    private List<String> timeSlots;
    private String creatorEmail;
    private List<String> invitedEmails;

    private Set<String> blockedSlots = new HashSet<>(); // 你說之後可以不用，但先留著不影響

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public Integer getInterval() { return interval; }
    public void setInterval(Integer interval) { this.interval = interval; }

    public List<String> getInvitees() { return invitees; }
    public void setInvitees(List<String> invitees) { this.invitees = invitees; }

    public List<String> getTimeSlots() { return timeSlots; }
    public void setTimeSlots(List<String> timeSlots) { this.timeSlots = timeSlots; }

    public String getCreatorEmail() { return creatorEmail; }
    public void setCreatorEmail(String creatorEmail) { this.creatorEmail = creatorEmail; }

    public List<String> getInvitedEmails() { return invitedEmails; }
    public void setInvitedEmails(List<String> invitedEmails) { this.invitedEmails = invitedEmails; }

    public Set<String> getBlockedSlots() { return blockedSlots; }
    public void setBlockedSlots(Set<String> blockedSlots) {
        this.blockedSlots = (blockedSlots != null) ? blockedSlots : new HashSet<>();
    }
}
