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
import edu.team13.helpdesk.user.persistence.UserAccount;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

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
    public Page<Ticket> findVisible(Actor actor, TicketFilter filter, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "page must be at least 0 and size must be between 1 and " + MAX_PAGE_SIZE);
        }
        Pageable newestFirst = PageRequest.of(page, size, Sort.by("createdAt", "id").descending());
        List<Specification<Ticket>> filters = new ArrayList<>();
        if (actor.role() == Role.REQUESTER) {
            filters.add(hasValue("requesterId", actor.id()));
        } else if (filter.mine()) {
            filters.add(hasValue("technicianId", actor.id()));
        }
        if (filter.technicianId() != null) {
            filters.add(hasValue("technicianId", filter.technicianId()));
        }
        if (filter.status() != null) {
            filters.add(hasValue("status", filter.status()));
        }
        if (filter.active()) {
            filters.add((ticket, query, criteria) -> ticket.get("status").in(WORKLOAD_STATUSES));
        }
        return tickets.findAll(Specification.allOf(filters), newestFirst);
    }

    @Transactional(readOnly = true)
    public Ticket findVisible(long id, Actor actor) {
        return tickets.findById(id)
                .filter(ticket -> ticket.isVisibleTo(actor))
                .orElseThrow(() -> new NotFoundException("ticket " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<StatusChange> history(long id, Actor actor) {
        return findVisible(id, actor).getHistoryFor(actor);
    }

    @Transactional(readOnly = true)
    public DashboardSummary dashboard(Actor actor) {
        if (actor.role() != Role.SUPERVISOR) {
            throw new NotAllowedException("only SUPERVISOR can see the dashboard");
        }
        return DashboardSummary.of(tickets.findAll(), now());
    }

    @Transactional(readOnly = true)
    public Map<Long, String> userNames(Collection<Long> userIds) {
        return users.findAllById(Set.copyOf(userIds)).stream()
                .collect(Collectors.toMap(UserAccount::getId, UserAccount::getName));
    }

    @Transactional(readOnly = true)
    public List<TechnicianWorkload> technicians(Actor actor) {
        if (actor.role() != Role.SUPERVISOR) {
            throw new NotAllowedException("only SUPERVISOR can see the technicians");
        }
        return users.findByRoleOrderByName(Role.TECHNICIAN).stream()
                .map(user -> new TechnicianWorkload(user.getId(), user.getName(), openTicketsOf(user.getId())))
                .toList();
    }

    public Ticket setPriority(long id, Actor actor, Priority priority) {
        Ticket ticket = findVisible(id, actor);
        ticket.setPriority(actor, priority);
        return ticket;
    }

    public Ticket assign(long id, Actor actor, Long technicianUserId) {
        Ticket ticket = findVisible(id, actor);
        UserAccount technician = lockTechnician(actor, technicianUserId, "assign tickets");
        ticket.assign(actor, technician.toActor(), (int) openTicketsOf(technicianUserId), now());
        return ticket;
    }

    public Ticket reassign(long id, Actor actor, Long technicianUserId, String reason) {
        Ticket ticket = findVisible(id, actor);
        UserAccount technician = lockTechnician(actor, technicianUserId, "reassign tickets");
        String previous = ticket.getTechnicianId().flatMap(users::findById).map(UserAccount::getName).orElse("nobody");
        ticket.reassign(actor, technician.toActor(), (int) openTicketsOf(technicianUserId), now(),
                "Reassigned from " + previous + " to " + technician.getName(), reason);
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

    private UserAccount lockTechnician(Actor actor, Long technicianUserId, String action) {
        if (actor.role() != Role.SUPERVISOR) {
            throw new NotAllowedException("only SUPERVISOR can " + action);
        }
        if (technicianUserId == null) {
            throw new IllegalArgumentException("technicianId is required");
        }
        return users.findWithLockById(technicianUserId)
                .orElseThrow(() -> new NotFoundException("user " + technicianUserId + " not found"));
    }

    private long openTicketsOf(long technicianUserId) {
        return tickets.countByTechnicianIdAndStatusIn(technicianUserId, WORKLOAD_STATUSES);
    }

    private static Specification<Ticket> hasValue(String field, Object value) {
        return (ticket, query, criteria) -> criteria.equal(ticket.get(field), value);
    }

    private Instant now() {
        return clock.instant();
    }
}
