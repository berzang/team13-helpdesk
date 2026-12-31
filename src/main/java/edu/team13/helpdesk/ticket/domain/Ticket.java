package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "tickets")
public class Ticket {

    public static final int MAX_OPEN_TICKETS_PER_TECHNICIAN = 5;
    public static final int MAX_REOPENS = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private long version;

    private long requesterId;

    @Column(length = 100)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    private Category category;

    @Column(length = 50)
    private String location;

    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    private TicketStatus status;

    @Enumerated(EnumType.STRING)
    private Priority priority;

    private Long technicianId;
    private Instant assignedAt;

    @Column(length = 1000)
    private String resolutionNote;

    private Instant resolvedAt;
    private int reopenCount;

    @ElementCollection
    @OrderColumn(name = "position")
    private List<StatusChange> history = new ArrayList<>();

    protected Ticket() {
    }

    private Ticket(long requesterId, String title, String description, Category category, String location,
                   Instant createdAt) {
        this.requesterId = requesterId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.location = location;
        this.createdAt = createdAt;
        this.status = TicketStatus.NEW;
    }

    public static Ticket create(Actor requester, String title, String description, Category category,
                                String location, Instant now) {
        requireRole(requester, Role.REQUESTER, "create tickets");
        if (category == null) {
            throw new IllegalArgumentException("category is required");
        }
        return new Ticket(requester.id(),
                requiredText("title", title, 100),
                requiredText("description", description, 2000),
                category,
                requiredText("location", location, 50),
                now);
    }

    public void setPriority(Actor actor, Priority newPriority) {
        requireRole(actor, Role.SUPERVISOR, "set priority");
        if (newPriority == null) {
            throw new IllegalArgumentException("priority is required");
        }
        if (status == TicketStatus.CLOSED) {
            throw new TicketRuleException("cannot change the priority of a ticket in status " + status);
        }
        this.priority = newPriority;
    }

    public void assign(Actor actor, Actor technician, int technicianOpenTickets, Instant now) {
        requireRole(actor, Role.SUPERVISOR, "assign tickets");
        requireStatus(TicketStatus.NEW, "assign");
        if (priority == null) {
            throw new TicketRuleException("priority must be set before assignment");
        }
        requireFreeTechnician(technician, technicianOpenTickets);
        this.technicianId = technician.id();
        this.assignedAt = now;
        changeStatus(TicketStatus.ASSIGNED, actor, now, null);
    }

    public void reassign(Actor actor, Actor technician, int technicianOpenTickets, Instant now, String handover,
                         String reason) {
        requireRole(actor, Role.SUPERVISOR, "reassign tickets");
        if (status != TicketStatus.ASSIGNED && status != TicketStatus.IN_PROGRESS) {
            throw new TicketRuleException("cannot reassign a ticket in status " + status);
        }
        if (Long.valueOf(technician.id()).equals(technicianId)) {
            throw new TicketRuleException("the ticket is already assigned to this technician");
        }
        requireFreeTechnician(technician, technicianOpenTickets);
        String note = handover + StatusChange.REASON_SEPARATOR + requiredText("reason", reason, 200);
        this.technicianId = technician.id();
        changeStatus(TicketStatus.ASSIGNED, actor, now, note);
    }

    public void start(Actor actor, Instant now) {
        requireStatus(TicketStatus.ASSIGNED, "start work");
        requireAssignedTechnician(actor, "start work");
        changeStatus(TicketStatus.IN_PROGRESS, actor, now, null);
    }

    public void resolve(Actor actor, String note, Instant now) {
        requireStatus(TicketStatus.IN_PROGRESS, "resolve");
        requireAssignedTechnician(actor, "resolve");
        this.resolutionNote = requiredText("resolution note", note, 1000);
        this.resolvedAt = now;
        changeStatus(TicketStatus.RESOLVED, actor, now, resolutionNote);
    }

    public void reopen(Actor actor, Instant now) {
        requireStatus(TicketStatus.RESOLVED, "reopen");
        if (!isRequester(actor)) {
            throw new NotAllowedException("only the requester can reopen the ticket");
        }
        if (reopenCount >= MAX_REOPENS) {
            throw new TicketRuleException("a ticket can be reopened at most " + MAX_REOPENS + " times");
        }
        this.reopenCount++;
        changeStatus(TicketStatus.ASSIGNED, actor, now, null);
    }

    public void close(Actor actor, Instant now) {
        requireStatus(TicketStatus.RESOLVED, "close");
        if (!isRequester(actor) && actor.role() != Role.SUPERVISOR) {
            throw new NotAllowedException("only the requester or a supervisor can close the ticket");
        }
        changeStatus(TicketStatus.CLOSED, actor, now, null);
    }

    private void changeStatus(TicketStatus newStatus, Actor actor, Instant now, String note) {
        history.add(new StatusChange(status, newStatus, actor.id(), now, note));
        this.status = newStatus;
    }

    public Instant getResponseDeadline() {
        return createdAt.plus(getEffectivePriority().getResponseTime());
    }

    public boolean isOverdue(Instant now) {
        return status == TicketStatus.NEW && now.isAfter(getResponseDeadline());
    }

    public boolean isEscalated(Instant now) {
        return status == TicketStatus.NEW && getEffectivePriority().getEscalationTime()
                .filter(time -> now.isAfter(createdAt.plus(time)))
                .isPresent();
    }

    public boolean isVisibleTo(Actor actor) {
        return actor.role() != Role.REQUESTER || isRequester(actor);
    }

    private Priority getEffectivePriority() {
        return getPriority().orElse(Priority.MEDIUM);
    }

    private boolean isRequester(Actor actor) {
        return actor.role() == Role.REQUESTER && actor.id() == requesterId;
    }

    private void requireStatus(TicketStatus expected, String action) {
        if (status != expected) {
            throw new TicketRuleException("cannot " + action + " a ticket in status " + status);
        }
    }

    private void requireAssignedTechnician(Actor actor, String action) {
        if (actor.role() != Role.TECHNICIAN || !Long.valueOf(actor.id()).equals(technicianId)) {
            throw new NotAllowedException("only the assigned technician can " + action);
        }
    }

    private static void requireFreeTechnician(Actor technician, int technicianOpenTickets) {
        if (technician.role() != Role.TECHNICIAN) {
            throw new TicketRuleException("tickets can only be assigned to technicians");
        }
        if (technicianOpenTickets >= MAX_OPEN_TICKETS_PER_TECHNICIAN) {
            throw new TicketRuleException(
                    "technician already has " + MAX_OPEN_TICKETS_PER_TECHNICIAN + " open tickets");
        }
    }

    private static void requireRole(Actor actor, Role role, String action) {
        if (actor.role() != role) {
            throw new NotAllowedException("only " + role + " can " + action);
        }
    }

    private static String requiredText(String field, String value, int maxLength) {
        String trimmed = value == null ? "" : value.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    public Long getId() {
        return id;
    }

    public long getRequesterId() {
        return requesterId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Category getCategory() {
        return category;
    }

    public String getLocation() {
        return location;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Optional<Priority> getPriority() {
        return Optional.ofNullable(priority);
    }

    public Optional<Long> getTechnicianId() {
        return Optional.ofNullable(technicianId);
    }

    public Optional<Instant> getAssignedAt() {
        return Optional.ofNullable(assignedAt);
    }

    public Optional<String> getResolutionNote() {
        return Optional.ofNullable(resolutionNote);
    }

    public Optional<Instant> getResolvedAt() {
        return Optional.ofNullable(resolvedAt);
    }

    public int getReopenCount() {
        return reopenCount;
    }

    public List<StatusChange> getHistory() {
        return List.copyOf(history);
    }

    public List<StatusChange> getHistoryFor(Actor viewer) {
        if (viewer.role() != Role.REQUESTER) {
            return getHistory();
        }
        return history.stream().map(StatusChange::withoutReason).toList();
    }
}
