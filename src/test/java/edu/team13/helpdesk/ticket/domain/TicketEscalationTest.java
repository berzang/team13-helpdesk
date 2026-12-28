package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TicketEscalationTest {

    private static final Instant CREATED = Instant.parse("2026-12-22T09:00:00Z");
    private static final Instant AFTER_4_HOURS = Instant.parse("2026-12-22T13:00:00Z");
    private static final Instant AFTER_24_HOURS = Instant.parse("2026-12-23T09:00:00Z");
    private static final Instant AFTER_48_HOURS = Instant.parse("2026-12-24T09:00:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);

    @Test
    void highPriorityTicketIsNotEscalatedExactlyAfterFourHours() {
        Ticket ticket = ticketWithPriority(Priority.HIGH);

        assertThat(ticket.isEscalated(AFTER_4_HOURS)).isFalse();
    }

    @Test
    void highPriorityTicketIsEscalatedOneSecondAfterFourHours() {
        Ticket ticket = ticketWithPriority(Priority.HIGH);

        assertThat(ticket.isEscalated(AFTER_4_HOURS.plusSeconds(1))).isTrue();
    }

    @Test
    void mediumPriorityTicketIsOverdueButNotEscalatedAfter24Hours() {
        Ticket ticket = ticketWithPriority(Priority.MEDIUM);

        assertThat(ticket.isOverdue(AFTER_24_HOURS.plusSeconds(1))).isTrue();
        assertThat(ticket.isEscalated(AFTER_24_HOURS.plusSeconds(1))).isFalse();
    }

    @Test
    void mediumPriorityTicketIsNotEscalatedExactlyAfter48Hours() {
        Ticket ticket = ticketWithPriority(Priority.MEDIUM);

        assertThat(ticket.isEscalated(AFTER_48_HOURS)).isFalse();
    }

    @Test
    void mediumPriorityTicketIsEscalatedOneSecondAfter48Hours() {
        Ticket ticket = ticketWithPriority(Priority.MEDIUM);

        assertThat(ticket.isEscalated(AFTER_48_HOURS.plusSeconds(1))).isTrue();
    }

    @Test
    void lowPriorityTicketIsOverdueButNeverEscalated() {
        Ticket ticket = ticketWithPriority(Priority.LOW);
        Instant after30Days = CREATED.plus(Duration.ofDays(30));

        assertThat(ticket.isOverdue(after30Days)).isTrue();
        assertThat(ticket.isEscalated(after30Days)).isFalse();
    }

    @Test
    void ticketWithoutPriorityIsEscalatedLikeMedium() {
        Ticket ticket = newTicket();

        assertThat(ticket.isEscalated(AFTER_48_HOURS)).isFalse();
        assertThat(ticket.isEscalated(AFTER_48_HOURS.plusSeconds(1))).isTrue();
    }

    @Test
    void assignedTicketIsNotEscalated() {
        Ticket ticket = ticketWithPriority(Priority.HIGH);
        ticket.assign(supervisor, technician, 0, AFTER_4_HOURS.plusSeconds(1));

        assertThat(ticket.isEscalated(AFTER_4_HOURS.plusSeconds(2))).isFalse();
    }

    private Ticket newTicket() {
        return Ticket.create(requester, "Projector broken", "Projector in B204 does not turn on",
                Category.HARDWARE, "B204", CREATED);
    }

    private Ticket ticketWithPriority(Priority priority) {
        Ticket ticket = newTicket();
        ticket.setPriority(supervisor, priority);
        return ticket;
    }
}
