package com.example.demo.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class MeetingParticipantId implements Serializable {

    @Column(name = "meeting_code", length = 16)
    private String meetingCode;

    @Column(name = "participant_email", length = 255)
    private String participantEmail;

    public String getMeetingCode() { return meetingCode; }
    public void setMeetingCode(String meetingCode) { this.meetingCode = meetingCode; }

    public String getParticipantEmail() { return participantEmail; }
    public void setParticipantEmail(String participantEmail) { this.participantEmail = participantEmail; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MeetingParticipantId that)) return false;
        return Objects.equals(meetingCode, that.meetingCode)
                && Objects.equals(participantEmail, that.participantEmail);
    }

    @Override
    public int hashCode() {
        return Objects.hash(meetingCode, participantEmail);
    }
}
