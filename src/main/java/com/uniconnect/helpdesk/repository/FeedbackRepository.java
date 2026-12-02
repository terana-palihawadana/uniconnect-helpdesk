package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.Feedback;
import com.uniconnect.helpdesk.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByTicket(Ticket ticket);
}