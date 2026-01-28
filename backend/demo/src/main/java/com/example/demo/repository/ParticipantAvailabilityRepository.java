package com.example.demo.repository;

import com.example.demo.entity.ParticipantAvailabilityEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipantAvailabilityRepository extends JpaRepository<ParticipantAvailabilityEntity, Long> {

    // 透過 participant.email 做查詢
    void deleteByMeetingCodeAndParticipant_Email(String meetingCode, String email);

    List<ParticipantAvailabilityEntity> findByMeetingCode(String meetingCode);
}
