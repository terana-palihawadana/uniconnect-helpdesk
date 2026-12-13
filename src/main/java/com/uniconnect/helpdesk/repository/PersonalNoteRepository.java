package com.uniconnect.helpdesk.repository;

import com.uniconnect.helpdesk.entity.PersonalNote;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PersonalNoteRepository extends JpaRepository<PersonalNote, Long> {
    List<PersonalNote> findByTicketAndUser(Ticket ticket, User user);
    List<PersonalNote> findByTicket(Ticket ticket);
    List<PersonalNote> findByUser(User user);
}