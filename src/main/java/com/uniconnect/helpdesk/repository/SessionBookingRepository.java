package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.SessionBooking;
import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SessionBookingRepository extends JpaRepository<SessionBooking, Long> {

    List<SessionBooking> findByStudentOrderByRequestedAtDesc(User student);

    List<SessionBooking> findByAcademicOrderByRequestedAtDesc(User academic);

    // Oldest first, so whoever has waited longest is seen first
    List<SessionBooking> findByAcademicAndStatusOrderByRequestedAtAsc(User academic, SessionBooking.BookingStatus status);
}