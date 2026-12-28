package edu.team13.helpdesk.ticket.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public record DashboardSummary(long open, long unassigned, long overdue, long escalated,
                               Map<Long, Long> openPerTechnician) {

    public static DashboardSummary of(List<Ticket> tickets, Instant now) {
        long open = tickets.stream().filter(ticket -> ticket.getStatus() != TicketStatus.CLOSED).count();
        long unassigned = tickets.stream().filter(ticket -> ticket.getStatus() == TicketStatus.NEW).count();
        long overdue = tickets.stream().filter(ticket -> ticket.isOverdue(now)).count();
        long escalated = tickets.stream().filter(ticket -> ticket.isEscalated(now)).count();
        Map<Long, Long> openPerTechnician = tickets.stream()
                .filter(DashboardSummary::countsAsWorkload)
                .collect(Collectors.groupingBy(ticket -> ticket.getTechnicianId().orElseThrow(),
                        Collectors.counting()));
        return new DashboardSummary(open, unassigned, overdue, escalated, openPerTechnician);
    }

    private static boolean countsAsWorkload(Ticket ticket) {
        return ticket.getStatus() == TicketStatus.ASSIGNED || ticket.getStatus() == TicketStatus.IN_PROGRESS;
    }
}
