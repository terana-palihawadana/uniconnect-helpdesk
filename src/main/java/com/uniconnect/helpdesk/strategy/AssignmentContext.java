package com.uniconnect.helpdesk.strategy;

import com.uniconnect.helpdesk.entity.Ticket;
import lombok.Setter;
import org.springframework.stereotype.Component;
import java.util.List;

@Setter
@Component
public class AssignmentContext {

    private AssignmentStrategy strategy;

    public int assign(List<Integer> staffIds, Ticket ticket) {
        if (strategy == null) {
            throw new IllegalStateException("Strategy not set");
        }
        return strategy.assignTicket(staffIds, ticket);
    }
}
