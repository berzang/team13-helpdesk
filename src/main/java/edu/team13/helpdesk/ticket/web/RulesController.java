package edu.team13.helpdesk.ticket.web;

import edu.team13.helpdesk.ticket.domain.Ticket;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RulesController {

    @GetMapping("/api/rules")
    public Rules rules() {
        return new Rules(Ticket.MAX_OPEN_TICKETS_PER_TECHNICIAN, Ticket.MAX_REOPENS);
    }

    public record Rules(int maxOpenTicketsPerTechnician, int maxReopens) {
    }
}
