package edu.team13.helpdesk.ticket.application;

import edu.team13.helpdesk.ticket.domain.Category;
import edu.team13.helpdesk.ticket.domain.DashboardSummary;
import edu.team13.helpdesk.ticket.domain.NotAllowedException;
import edu.team13.helpdesk.ticket.domain.Priority;
import edu.team13.helpdesk.ticket.domain.StatusChange;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketStatus;
import edu.team13.helpdesk.ticket.persistence.TicketRepository;
import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

@Service
@Transactional
public class TicketService {

    private static final int MAX_PAGE_SIZE = 100;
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
    public Page<Ticket> findVisible(Actor actor, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "page must be at least 0 and size must be between 1 and " + MAX_PAGE_SIZE);
        }
        Pageable newestFirst = PageRequest.of(page, size, Sort.by("createdAt", "id").descending());
        return actor.role() == Role.REQUESTER
                ? tickets.findByRequesterId(actor.id(), newestFirst)
                : tickets.findAll(newestFirst);
    }

    @Transactional(readOnly = true)
    public Ticket findVisible(long id, Actor actor) {
        return tickets.findById(id)
                .filter(ticket -> ticket.isVisibleTo(actor))
                .orElseThrow(() -> new NotFoundException("ticket " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<StatusChange> history(long id, Actor actor) {
        return findVisible(id, actor).getHistory();
    }

    @Transactional(readOnly = true)
    public DashboardSummary dashboard(Actor actor) {
        if (actor.role() != Role.SUPERVISOR) {
            throw new NotAllowedException("only SUPERVISOR can see the dashboard");
        }
        return DashboardSummary.of(tickets.findAll(), now());
    }

    public Ticket setPriority(long id, Actor actor, Priority priority) {
        Ticket ticket = findVisible(id, actor);
        ticket.setPriority(actor, priority);
        return ticket;
    }

    public Ticket assign(long id, Actor actor, Long technicianUserId) {
        Ticket ticket = findVisible(id, actor);
        if (actor.role() != Role.SUPERVISOR) {
            throw new NotAllowedException("only SUPERVISOR can assign tickets");
        }
        if (technicianUserId == null) {
            throw new IllegalArgumentException("technicianId is required");
        }
        Actor technician = users.findWithLockById(technicianUserId)
                .orElseThrow(() -> new NotFoundException("user " + technicianUserId + " not found"))
                .toActor();
        long openTickets = tickets.countByTechnicianIdAndStatusIn(technicianUserId, WORKLOAD_STATUSES);
        ticket.assign(actor, technician, (int) openTickets, now());
        return ticket;
    }

    public Ticket start(long id, Actor actor) {
        Ticket ticket = findVisible(id, actor);
        ticket.start(actor, now());
        return ticket;
    }

    public Ticket resolve(long id, Actor actor, String note) {
        Ticket ticket = findVisible(id, actor);
        ticket.resolve(actor, note, now());
        return ticket;
    }

    public Ticket reopen(long id, Actor actor) {
        Ticket ticket = findVisible(id, actor);
        ticket.reopen(actor, now());
        return ticket;
    }

    public Ticket close(long id, Actor actor) {
        Ticket ticket = findVisible(id, actor);
        ticket.close(actor, now());
        return ticket;
    }

    private Instant now() {
        return clock.instant();
    }
}
