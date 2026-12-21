package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TicketTest {

    private static final Instant NOW = Instant.parse("2026-12-22T09:00:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);

    @Test
    void newTicketStartsAsNewWithoutPriorityOrTechnician() {
        Ticket ticket = Ticket.create(requester, "Projector broken", "Projector in B204 does not turn on",
                Category.HARDWARE, "B204", NOW);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
        assertThat(ticket.getPriority()).isEmpty();
        assertThat(ticket.getTechnicianId()).isEmpty();
        assertThat(ticket.getReopenCount()).isZero();
        assertThat(ticket.getRequesterId()).isEqualTo(1L);
        assertThat(ticket.getCreatedAt()).isEqualTo(NOW);
    }
}
