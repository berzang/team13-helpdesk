package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketHistoryTest {

    private static final Instant CREATED = Instant.parse("2026-12-22T09:00:00Z");
    private static final Instant ASSIGNED = Instant.parse("2026-12-22T10:00:00Z");
    private static final Instant STARTED = Instant.parse("2026-12-22T11:00:00Z");
    private static final Instant RESOLVED = Instant.parse("2026-12-22T12:00:00Z");
    private static final Instant CLOSED = Instant.parse("2026-12-22T13:00:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);

    @Test
    void newTicketHasEmptyHistory() {
        Ticket ticket = newTicket();

        assertThat(ticket.getHistory()).isEmpty();
    }

    @Test
    void assigningAddsEntryWithSupervisorAndTime() {
        Ticket ticket = assignedTicket();

        assertThat(ticket.getHistory()).containsExactly(
                new StatusChange(TicketStatus.NEW, TicketStatus.ASSIGNED, 2L, ASSIGNED, null));
    }

    @Test
    void resolvingAddsEntryWithResolutionNote() {
        Ticket ticket = resolvedTicket();

        assertThat(ticket.getHistory()).last().isEqualTo(
                new StatusChange(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, 3L, RESOLVED, "Lamp replaced"));
    }

    @Test
    void fullLifecycleAddsFourEntriesInOrder() {
        Ticket ticket = resolvedTicket();

        ticket.close(requester, CLOSED);

        assertThat(ticket.getHistory()).containsExactly(
                new StatusChange(TicketStatus.NEW, TicketStatus.ASSIGNED, 2L, ASSIGNED, null),
                new StatusChange(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, 3L, STARTED, null),
                new StatusChange(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, 3L, RESOLVED, "Lamp replaced"),
                new StatusChange(TicketStatus.RESOLVED, TicketStatus.CLOSED, 1L, CLOSED, null));
    }

    @Test
    void rejectedThirdReopenAddsNoEntry() {
        Ticket ticket = resolvedTicket();
        reopenAndResolveAgain(ticket);
        reopenAndResolveAgain(ticket);
        List<StatusChange> before = ticket.getHistory();

        assertThatThrownBy(() -> ticket.reopen(requester, CLOSED))
                .isInstanceOf(TicketRuleException.class);

        assertThat(before).hasSize(9);
        assertThat(before.get(3)).isEqualTo(
                new StatusChange(TicketStatus.RESOLVED, TicketStatus.ASSIGNED, 1L, RESOLVED, null));
        assertThat(ticket.getHistory()).hasSize(9);
    }

    @Test
    void historyCannotBeModifiedFromOutside() {
        Ticket ticket = assignedTicket();
        StatusChange extra = new StatusChange(TicketStatus.ASSIGNED, TicketStatus.CLOSED, 1L, CLOSED, null);

        assertThatThrownBy(() -> ticket.getHistory().add(extra))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(ticket.getHistory()).hasSize(1);
    }

    private Ticket newTicket() {
        return Ticket.create(requester, "Projector broken", "Projector in B204 does not turn on",
                Category.HARDWARE, "B204", CREATED);
    }

    private Ticket assignedTicket() {
        Ticket ticket = newTicket();
        ticket.setPriority(supervisor, Priority.MEDIUM);
        ticket.assign(supervisor, technician, 0, ASSIGNED);
        return ticket;
    }

    private Ticket resolvedTicket() {
        Ticket ticket = assignedTicket();
        ticket.start(technician, STARTED);
        ticket.resolve(technician, "Lamp replaced", RESOLVED);
        return ticket;
    }

    private void reopenAndResolveAgain(Ticket ticket) {
        ticket.reopen(requester, RESOLVED);
        ticket.start(technician, RESOLVED);
        ticket.resolve(technician, "Lamp replaced again", RESOLVED);
    }
}
