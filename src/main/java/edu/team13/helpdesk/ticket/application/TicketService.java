package edu.team13.helpdesk.ticket.application;

import edu.team13.helpdesk.ticket.domain.Category;
import edu.team13.helpdesk.ticket.domain.Priority;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketStatus;
import edu.team13.helpdesk.ticket.persistence.TicketRepository;
import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

@Service
@Transactional
public class TicketService {

    private static final EnumSet<TicketStatus> WORKLOAD_STATUSES =
            EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS);

    private final TicketRepository tickets;
    private final UserAccountRepository users;
    private final Clock clock;

    public TicketService(TicketRepository tickets, UserAccountRepository users, Clock clock) {
        this.tickets = tickets;
        this.users = users;
        this.clock = clock;
    }

    public Ticket create(Actor requester, String title, String description, Category category, String location) {
        return tickets.save(Ticket.create(requester, title, description, category, location, now()));
    }

    @Transactional(readOnly = true)
    public List<Ticket> findVisible(Actor actor) {
        return tickets.findAllByOrderByCreatedAtDesc().stream()
                .filter(ticket -> ticket.isVisibleTo(actor))
                .toList();
    }

    @Transactional(readOnly = true)
    public Ticket findVisible(long id, Actor actor) {
        Ticket ticket = find(id);
        if (!ticket.isVisibleTo(actor)) {
            throw ticketNotFound(id);
        }
        return ticket;
    }

    public Ticket setPriority(long id, Actor actor, Priority priority) {
        Ticket ticket = find(id);
        ticket.setPriority(actor, priority);
        return ticket;
    }

    public Ticket assign(long id, Actor actor, long technicianUserId) {
        Ticket ticket = find(id);
        Actor technician = users.findById(technicianUserId)
                .orElseThrow(() -> new NotFoundException("user " + technicianUserId + " not found"))
                .toActor();
        long openTickets = tickets.countByTechnicianIdAndStatusIn(technicianUserId, WORKLOAD_STATUSES);
        ticket.assign(actor, technician, (int) openTickets, now());
        return ticket;
    }

    public Ticket start(long id, Actor actor) {
        Ticket ticket = find(id);
        ticket.start(actor, now());
        return ticket;
    }

    public Ticket resolve(long id, Actor actor, String note) {
        Ticket ticket = find(id);
        ticket.resolve(actor, note, now());
        return ticket;
    }

    public Ticket reopen(long id, Actor actor) {
        Ticket ticket = find(id);
        ticket.reopen(actor, now());
        return ticket;
    }

    public Ticket close(long id, Actor actor) {
        Ticket ticket = find(id);
        ticket.close(actor, now());
        return ticket;
    }

    private Ticket find(long id) {
        return tickets.findById(id).orElseThrow(() -> ticketNotFound(id));
    }

    private static NotFoundException ticketNotFound(long id) {
        return new NotFoundException("ticket " + id + " not found");
    }

    private Instant now() {
        return clock.instant();
    }
}
