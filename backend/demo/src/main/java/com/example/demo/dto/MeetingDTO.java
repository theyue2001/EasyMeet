package com.example.demo.dto;

import java.util.List;

public class MeetingDTO {
    private String title;
    private String startDate;
    private String endDate;
    private String startTime;
    private String endTime;
    private int interval;
    private List<String> invitees;
    private List<String> timeSlots;
    private String creatorEmail;
    private List<String> invitedEmails;
    private java.util.Set<String> blockedSlots = new java.util.HashSet<>();

    // 🧠 Getters & Setters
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

    public int getInterval() { return interval; }
    public void setInterval(int interval) { this.interval = interval; }

    public List<String> getInvitees() { return invitees; }
    public void setInvitees(List<String> invitees) { this.invitees = invitees; }

    public List<String> getTimeSlots() {
        return timeSlots;
    }
    public void setTimeSlots(List<String> timeSlots) {
        this.timeSlots = timeSlots;
    }

    public String getCreatorEmail() {
        return creatorEmail;
    }

    public void setCreatorEmail(String creatorEmail) {
        this.creatorEmail = creatorEmail;
    }
    public List<String> getInvitedEmails() {
        return invitedEmails;
    }

    public void setInvitedEmails(List<String> invitedEmails) {
        this.invitedEmails = invitedEmails;
    }

    public java.util.Set<String> getBlockedSlots() { 
    return blockedSlots; 
    }
    public void setBlockedSlots(java.util.Set<String> blockedSlots) { 
        this.blockedSlots = blockedSlots != null ? blockedSlots : new java.util.HashSet<>(); 
    }
}
