package com.example.demo.models;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "meetings")
public class Meeting {

  @Id
  @Column(length = 64)
  private String code;                 // 直接用你原本的會議代碼

  private String title;

  @Column(nullable = false)
  private String creatorEmail;

  // 與你的 MeetingDTO 對齊（字串即可）
  private String startDate;
  private String endDate;
  private String startTime;
  private String endTime;

  private Integer intervalMinutes;     // 對應 DTO 的 interval

  // 受邀名單：最小做法，用 ElementCollection，不用多一個實體
  @ElementCollection
  @CollectionTable(name = "meeting_invited", joinColumns = @JoinColumn(name = "meeting_code"))
  @Column(name = "email")
  private Set<String> invitedEmails = new HashSet<>();

  // ===== getters / setters =====
  public String getCode() { return code; }
  public void setCode(String code) { this.code = code; }

  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }

  public String getCreatorEmail() { return creatorEmail; }
  public void setCreatorEmail(String creatorEmail) { this.creatorEmail = creatorEmail; }

  public String getStartDate() { return startDate; }
  public void setStartDate(String startDate) { this.startDate = startDate; }

  public String getEndDate() { return endDate; }
  public void setEndDate(String endDate) { this.endDate = endDate; }

  public String getStartTime() { return startTime; }
  public void setStartTime(String startTime) { this.startTime = startTime; }

  public String getEndTime() { return endTime; }
  public void setEndTime(String endTime) { this.endTime = endTime; }

  public Integer getIntervalMinutes() { return intervalMinutes; }
  public void setIntervalMinutes(Integer intervalMinutes) { this.intervalMinutes = intervalMinutes; }

  public Set<String> getInvitedEmails() { return invitedEmails; }
  public void setInvitedEmails(Set<String> invitedEmails) { this.invitedEmails = invitedEmails; }
}
