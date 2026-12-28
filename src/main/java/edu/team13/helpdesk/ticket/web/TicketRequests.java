package edu.team13.helpdesk.ticket.web;

import edu.team13.helpdesk.ticket.domain.Category;
import edu.team13.helpdesk.ticket.domain.Priority;

public final class TicketRequests {

    private TicketRequests() {
    }

    public record Create(String title, String description, Category category, String location) {
    }

    public record SetPriority(Priority priority) {
    }

    public record Assign(Long technicianId) {
    }

    public record Reassign(Long technicianId, String reason) {
    }

    public record Resolve(String note) {
    }
}
