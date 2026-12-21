package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;

import java.time.Instant;
import java.util.Optional;

public class Ticket {

    private final long requesterId;
    private final String title;
    private final String description;
    private final Category category;
    private final String location;
    private final Instant createdAt;
    private TicketStatus status;
    private Priority priority;
    private Long technicianId;
    private int reopenCount;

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
        return new Ticket(requester.id(), title, description, category, location, now);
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

    public int getReopenCount() {
        return reopenCount;
    }
}
