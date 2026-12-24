package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TicketVisibilityTest {

    private static final Instant CREATED = Instant.parse("2026-12-22T09:00:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);
    private final Actor otherRequester = new Actor(5L, Role.REQUESTER);

    private final Ticket ticket = Ticket.create(requester, "Projector broken",
            "Projector in B204 does not turn on", Category.HARDWARE, "B204", CREATED);

    @Test
    void requesterSeesOwnTicket() {
        assertThat(ticket.isVisibleTo(requester)).isTrue();
    }

    @Test
    void otherRequesterCannotSeeTicket() {
        assertThat(ticket.isVisibleTo(otherRequester)).isFalse();
    }

    @Test
    void technicianSeesTicketThatIsNotAssignedToThem() {
        assertThat(ticket.isVisibleTo(technician)).isTrue();
    }

    @Test
    void supervisorSeesTicket() {
        assertThat(ticket.isVisibleTo(supervisor)).isTrue();
    }
}
