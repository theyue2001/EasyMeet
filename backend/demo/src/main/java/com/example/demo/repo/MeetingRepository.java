package com.example.demo.repo;

import com.example.demo.models.Meeting;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MeetingRepository extends JpaRepository<Meeting, String> {

  List<Meeting> findByCreatorEmail(String creatorEmail);

  // 查「我參與的會議」（受邀且不是自己建立）
  @Query("""
     select distinct m
     from Meeting m join m.invitedEmails i
     where i = :email and m.creatorEmail <> :email
  """)
  List<Meeting> findParticipated(@Param("email") String email);
}
