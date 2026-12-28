package edu.team13.helpdesk.ticket.application;

import edu.team13.helpdesk.ticket.domain.TicketStatus;

public record TicketFilter(TicketStatus status, boolean active, Long technicianId, boolean mine) {
}
