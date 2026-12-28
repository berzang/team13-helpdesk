package edu.team13.helpdesk.ticket.web;

import edu.team13.helpdesk.ticket.domain.Category;
import edu.team13.helpdesk.ticket.domain.Priority;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketStatus;

import java.time.Instant;
import java.util.Map;

public record TicketResponse(
        Long id,
        String title,
        String description,
        Category category,
        String location,
        TicketStatus status,
        Priority priority,
        long requesterId,
        String requesterName,
        Long technicianId,
        String technicianName,
        Instant createdAt,
        Instant assignedAt,
        String resolutionNote,
        Instant resolvedAt,
        int reopenCount,
        Instant responseDeadline,
        boolean overdue,
        boolean escalated) {

    public static TicketResponse from(Ticket ticket, Map<Long, String> names, Instant now) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getLocation(),
                ticket.getStatus(),
                ticket.getPriority().orElse(null),
                ticket.getRequesterId(),
                names.get(ticket.getRequesterId()),
                ticket.getTechnicianId().orElse(null),
                ticket.getTechnicianId().map(names::get).orElse(null),
                ticket.getCreatedAt(),
                ticket.getAssignedAt().orElse(null),
                ticket.getResolutionNote().orElse(null),
                ticket.getResolvedAt().orElse(null),
                ticket.getReopenCount(),
                ticket.getResponseDeadline(),
                ticket.isOverdue(now),
                ticket.isEscalated(now));
    }
}
