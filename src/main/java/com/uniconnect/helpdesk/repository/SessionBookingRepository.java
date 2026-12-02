package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.SessionBooking;
import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SessionBookingRepository extends JpaRepository<SessionBooking, Long> {

    List<SessionBooking> findByStudent(User student);

    List<SessionBooking> findByAcademic(User academic);

    List<SessionBooking> findByAcademicAndStatus(User academic, SessionBooking.BookingStatus status);
}