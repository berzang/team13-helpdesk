package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TicketDeadlineTest {

    private static final Instant CREATED = Instant.parse("2026-12-22T09:00:00Z");
    private static final Instant AFTER_4_HOURS = Instant.parse("2026-12-22T13:00:00Z");
    private static final Instant AFTER_24_HOURS = Instant.parse("2026-12-23T09:00:00Z");
    private static final Instant AFTER_72_HOURS = Instant.parse("2026-12-25T09:00:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);

    @Test
    void highPriorityDeadlineIsFourHoursAfterCreation() {
        Ticket ticket = ticketWithPriority(Priority.HIGH);

        assertThat(ticket.getResponseDeadline()).isEqualTo(AFTER_4_HOURS);
    }

    @Test
    void mediumPriorityDeadlineIs24HoursAfterCreation() {
        Ticket ticket = ticketWithPriority(Priority.MEDIUM);

        assertThat(ticket.getResponseDeadline()).isEqualTo(AFTER_24_HOURS);
    }

    @Test
    void lowPriorityDeadlineIs72HoursAfterCreation() {
        Ticket ticket = ticketWithPriority(Priority.LOW);

        assertThat(ticket.getResponseDeadline()).isEqualTo(AFTER_72_HOURS);
    }

    @Test
    void ticketWithoutPriorityUsesMediumDeadline() {
        Ticket ticket = newTicket();

        assertThat(ticket.getResponseDeadline()).isEqualTo(AFTER_24_HOURS);
    }

    @Test
    void changingPriorityChangesDeadline() {
        Ticket ticket = ticketWithPriority(Priority.LOW);

        ticket.setPriority(supervisor, Priority.HIGH);

        assertThat(ticket.getResponseDeadline()).isEqualTo(AFTER_4_HOURS);
    }

    @Test
    void newTicketIsNotOverdueExactlyAtDeadline() {
        Ticket ticket = ticketWithPriority(Priority.HIGH);

        assertThat(ticket.isOverdue(AFTER_4_HOURS)).isFalse();
    }

    @Test
    void newTicketIsOverdueOneSecondAfterDeadline() {
        Ticket ticket = ticketWithPriority(Priority.HIGH);

        assertThat(ticket.isOverdue(AFTER_4_HOURS.plusSeconds(1))).isTrue();
    }

    @Test
    void assignedTicketIsNotOverdueAfterDeadline() {
        Ticket ticket = ticketWithPriority(Priority.HIGH);
        ticket.assign(supervisor, technician, 0, CREATED.plusSeconds(60));

        assertThat(ticket.isOverdue(AFTER_4_HOURS.plusSeconds(1))).isFalse();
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
