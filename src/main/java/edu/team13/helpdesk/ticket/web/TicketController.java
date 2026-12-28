package edu.team13.helpdesk.ticket.web;

import edu.team13.helpdesk.config.HelpdeskUser;
import edu.team13.helpdesk.ticket.application.TicketFilter;
import edu.team13.helpdesk.ticket.application.TicketService;
import edu.team13.helpdesk.ticket.domain.StatusChange;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService service;
    private final Clock clock;

    public TicketController(TicketService service, Clock clock) {
        this.service = service;
        this.clock = clock;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(@AuthenticationPrincipal HelpdeskUser user, @RequestBody TicketRequests.Create body) {
        return response(service.create(user.actor(), body.title(), body.description(), body.category(),
                body.location()));
    }

    @GetMapping
    public ResponseEntity<List<TicketResponse>> list(@AuthenticationPrincipal HelpdeskUser user,
                                                     @RequestParam(required = false) TicketStatus status,
                                                     @RequestParam(defaultValue = "false") boolean active,
                                                     @RequestParam(required = false) Long technicianId,
                                                     @RequestParam(defaultValue = "false") boolean mine,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        Page<Ticket> tickets = service.findVisible(user.actor(),
                new TicketFilter(status, active, technicianId, mine), page, size);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(tickets.getTotalElements()))
                .body(responses(tickets.getContent()));
    }

    @GetMapping("/{id}")
    public TicketResponse get(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id) {
        return response(service.findVisible(id, user.actor()));
    }

    @GetMapping("/{id}/history")
    public List<HistoryEntry> history(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id) {
        List<StatusChange> changes = service.history(id, user.actor());
        Map<Long, String> names = service.userNames(changes.stream().map(StatusChange::actorId).toList());
        return changes.stream().map(change -> HistoryEntry.from(change, names)).toList();
    }

    @PutMapping("/{id}/priority")
    public TicketResponse setPriority(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id,
                                      @RequestBody TicketRequests.SetPriority body) {
        return response(service.setPriority(id, user.actor(), body.priority()));
    }

    @PostMapping("/{id}/assign")
    public TicketResponse assign(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id,
                                 @RequestBody TicketRequests.Assign body) {
        return response(service.assign(id, user.actor(), body.technicianId()));
    }

    @PostMapping("/{id}/reassign")
    public TicketResponse reassign(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id,
                                   @RequestBody TicketRequests.Reassign body) {
        return response(service.reassign(id, user.actor(), body.technicianId(), body.reason()));
    }

    @PostMapping("/{id}/start")
    public TicketResponse start(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id) {
        return response(service.start(id, user.actor()));
    }

    @PostMapping("/{id}/resolve")
    public TicketResponse resolve(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id,
                                  @RequestBody TicketRequests.Resolve body) {
        return response(service.resolve(id, user.actor(), body.note()));
    }

    @PostMapping("/{id}/reopen")
    public TicketResponse reopen(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id) {
        return response(service.reopen(id, user.actor()));
    }

    @PostMapping("/{id}/close")
    public TicketResponse close(@AuthenticationPrincipal HelpdeskUser user, @PathVariable long id) {
        return response(service.close(id, user.actor()));
    }

    private TicketResponse response(Ticket ticket) {
        return responses(List.of(ticket)).getFirst();
    }

    private List<TicketResponse> responses(List<Ticket> tickets) {
        Map<Long, String> names = service.userNames(tickets.stream()
                .flatMap(ticket -> Stream.concat(Stream.of(ticket.getRequesterId()), ticket.getTechnicianId().stream()))
                .toList());
        Instant now = clock.instant();
        return tickets.stream().map(ticket -> TicketResponse.from(ticket, names, now)).toList();
    }
}
