package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DashboardSummaryTest {

    private static final Instant CREATED = Instant.parse("2026-12-22T09:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-22T10:00:00Z");
    private static final Instant AFTER_24_HOURS = Instant.parse("2026-12-23T09:00:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);
    private final Actor otherTechnician = new Actor(4L, Role.TECHNICIAN);

    @Test
    void emptyListGivesZeroCountsAndEmptyMap() {
        DashboardSummary summary = DashboardSummary.of(List.of(), NOW);

        assertThat(summary.open()).isZero();
        assertThat(summary.unassigned()).isZero();
        assertThat(summary.overdue()).isZero();
        assertThat(summary.escalated()).isZero();
        assertThat(summary.openPerTechnician()).isEmpty();
    }

    @Test
    void closedTicketIsNotCountedAsOpen() {
        DashboardSummary summary = DashboardSummary.of(
                List.of(closedTicket(technician), newTicket(CREATED)), NOW);

        assertThat(summary.open()).isEqualTo(1);
        assertThat(summary.openPerTechnician()).isEmpty();
    }

    @Test
    void newTicketsAreCountedAsUnassigned() {
        DashboardSummary summary = DashboardSummary.of(
                List.of(newTicket(CREATED), newTicket(CREATED), assignedTicket(technician)), NOW);

        assertThat(summary.unassigned()).isEqualTo(2);
        assertThat(summary.open()).isEqualTo(3);
    }

    @Test
    void assignedAndInProgressTicketsAreCountedPerTechnician() {
        DashboardSummary summary = DashboardSummary.of(
                List.of(assignedTicket(technician), assignedTicket(technician), inProgressTicket(otherTechnician)),
                NOW);

        assertThat(summary.openPerTechnician()).isEqualTo(Map.of(3L, 2L, 4L, 1L));
    }

    @Test
    void resolvedTicketIsOpenButNotInTechnicianWorkload() {
        DashboardSummary summary = DashboardSummary.of(List.of(resolvedTicket(technician)), NOW);

        assertThat(summary.open()).isEqualTo(1);
        assertThat(summary.openPerTechnician()).isEmpty();
    }

    @Test
    void onlyNewTicketAfterItsDeadlineIsCountedAsOverdue() {
        Ticket afterDeadline = newTicket(CREATED.minusSeconds(1));
        Ticket exactlyAtDeadline = newTicket(CREATED);

        DashboardSummary summary = DashboardSummary.of(List.of(afterDeadline, exactlyAtDeadline), AFTER_24_HOURS);

        assertThat(summary.overdue()).isEqualTo(1);
    }

    @Test
    void escalatedTicketsAreCountedSeparatelyFromOverdueTickets() {
        Ticket high = newTicket(CREATED);
        high.setPriority(supervisor, Priority.HIGH);
        Ticket low = newTicket(CREATED.minusSeconds(72 * 3600));
        low.setPriority(supervisor, Priority.LOW);

        DashboardSummary summary = DashboardSummary.of(List.of(high, low), AFTER_24_HOURS);

        assertThat(summary.overdue()).isEqualTo(2);
        assertThat(summary.escalated()).isEqualTo(1);
    }

    private Ticket newTicket(Instant createdAt) {
        return Ticket.create(requester, "Projector broken", "Projector in B204 does not turn on",
                Category.HARDWARE, "B204", createdAt);
    }

    private Ticket assignedTicket(Actor assignee) {
        Ticket ticket = newTicket(CREATED);
        ticket.setPriority(supervisor, Priority.MEDIUM);
        ticket.assign(supervisor, assignee, 0, CREATED.plusSeconds(60));
        return ticket;
    }

    private Ticket inProgressTicket(Actor assignee) {
        Ticket ticket = assignedTicket(assignee);
        ticket.start(assignee, CREATED.plusSeconds(120));
        return ticket;
    }

    private Ticket resolvedTicket(Actor assignee) {
        Ticket ticket = inProgressTicket(assignee);
        ticket.resolve(assignee, "Replaced the power cable", CREATED.plusSeconds(180));
        return ticket;
    }

    private Ticket closedTicket(Actor assignee) {
        Ticket ticket = resolvedTicket(assignee);
        ticket.close(requester, CREATED.plusSeconds(240));
        return ticket;
    }
}
