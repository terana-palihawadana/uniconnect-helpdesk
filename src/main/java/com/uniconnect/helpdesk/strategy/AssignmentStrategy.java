package com.uniconnect.helpdesk.strategy;

import java.util.List;
import com.uniconnect.helpdesk.entity.Ticket;

public interface AssignmentStrategy {
    int assignTicket(List<Integer> staffIds, Ticket ticket);
}
