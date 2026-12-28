package edu.team13.helpdesk.ticket.web;

import edu.team13.helpdesk.config.HelpdeskUser;
import edu.team13.helpdesk.ticket.application.TicketService;
import edu.team13.helpdesk.ticket.domain.DashboardSummary;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final TicketService service;

    public DashboardController(TicketService service) {
        this.service = service;
    }

    @GetMapping
    public DashboardSummary dashboard(@AuthenticationPrincipal HelpdeskUser user) {
        return service.dashboard(user.actor());
    }
}
