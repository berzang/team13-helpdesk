package edu.team13.helpdesk.ticket.web;

import edu.team13.helpdesk.config.HelpdeskUser;
import edu.team13.helpdesk.ticket.application.TechnicianWorkload;
import edu.team13.helpdesk.ticket.application.TicketService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TechnicianController {

    private final TicketService service;

    public TechnicianController(TicketService service) {
        this.service = service;
    }

    @GetMapping("/api/technicians")
    public List<TechnicianWorkload> technicians(@AuthenticationPrincipal HelpdeskUser user) {
        return service.technicians(user.actor());
    }
}
