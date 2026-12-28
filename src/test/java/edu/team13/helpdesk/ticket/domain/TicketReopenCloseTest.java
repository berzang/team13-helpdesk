package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketReopenCloseTest {

    private static final Instant CREATED = Instant.parse("2026-12-22T09:00:00Z");
    private static final Instant ASSIGNED = Instant.parse("2026-12-22T10:00:00Z");
    private static final Instant RESOLVED = Instant.parse("2026-12-22T12:00:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor otherRequester = new Actor(5L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);

    @Test
    void requesterReopensResolvedTicket() {
        Ticket ticket = resolvedTicket();

        ticket.reopen(requester, RESOLVED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(ticket.getTechnicianId()).contains(3L);
        assertThat(ticket.getReopenCount()).isEqualTo(1);
    }

    @Test
    void requesterReopensSecondTime() {
        Ticket ticket = resolvedTicket();
        reopenAndResolveAgain(ticket);

        ticket.reopen(requester, RESOLVED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(ticket.getReopenCount()).isEqualTo(2);
    }

    @Test
    void rejectsThirdReopen() {
        Ticket ticket = resolvedTicket();
        reopenAndResolveAgain(ticket);
        reopenAndResolveAgain(ticket);

        assertThatThrownBy(() -> ticket.reopen(requester, RESOLVED))
                .isInstanceOf(TicketRuleException.class)
                .hasMessageContaining("2");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getReopenCount()).isEqualTo(2);
    }

    @Test
    void otherRequesterCannotReopen() {
        Ticket ticket = resolvedTicket();

        assertThatThrownBy(() -> ticket.reopen(otherRequester, RESOLVED))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getReopenCount()).isZero();
    }

    @Test
    void supervisorCannotReopen() {
        Ticket ticket = resolvedTicket();

        assertThatThrownBy(() -> ticket.reopen(supervisor, RESOLVED))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    }

    @Test
    void cannotReopenTicketThatIsNotResolved() {
        Ticket ticket = resolvedTicket();
        ticket.reopen(requester, RESOLVED);

        assertThatThrownBy(() -> ticket.reopen(requester, RESOLVED))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(ticket.getReopenCount()).isEqualTo(1);
    }

    @Test
    void requesterClosesResolvedTicket() {
        Ticket ticket = resolvedTicket();

        ticket.close(requester, RESOLVED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
    }

    @Test
    void supervisorClosesResolvedTicket() {
        Ticket ticket = resolvedTicket();

        ticket.close(supervisor, RESOLVED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
    }

    @Test
    void technicianCannotClose() {
        Ticket ticket = resolvedTicket();

        assertThatThrownBy(() -> ticket.close(technician, RESOLVED))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    }

    @Test
    void otherRequesterCannotClose() {
        Ticket ticket = resolvedTicket();

        assertThatThrownBy(() -> ticket.close(otherRequester, RESOLVED))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    }

    @Test
    void cannotCloseTicketThatIsNotResolved() {
        Ticket ticket = assignedTicket();

        assertThatThrownBy(() -> ticket.close(supervisor, RESOLVED))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
    }

    @Test
    void closedTicketCannotBeReopened() {
        Ticket ticket = resolvedTicket();
        ticket.close(requester, RESOLVED);

        assertThatThrownBy(() -> ticket.reopen(requester, RESOLVED))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
    }

    @Test
    void closedTicketCannotBeClosedAgain() {
        Ticket ticket = resolvedTicket();
        ticket.close(requester, RESOLVED);

        assertThatThrownBy(() -> ticket.close(supervisor, RESOLVED))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.CLOSED);
    }

    @Test
    void priorityOfClosedTicketCannotBeChanged() {
        Ticket ticket = resolvedTicket();
        ticket.close(requester, RESOLVED);

        assertThatThrownBy(() -> ticket.setPriority(supervisor, Priority.HIGH))
                .isInstanceOf(TicketRuleException.class)
                .hasMessageContaining("CLOSED");
        assertThat(ticket.getPriority()).contains(Priority.MEDIUM);
    }

    @Test
    void priorityOfResolvedTicketCanStillBeChanged() {
        Ticket ticket = resolvedTicket();

        ticket.setPriority(supervisor, Priority.HIGH);

        assertThat(ticket.getPriority()).contains(Priority.HIGH);
    }

    private Ticket assignedTicket() {
        Ticket ticket = Ticket.create(requester, "Projector broken", "Projector in B204 does not turn on",
                Category.HARDWARE, "B204", CREATED);
        ticket.setPriority(supervisor, Priority.MEDIUM);
        ticket.assign(supervisor, technician, 0, ASSIGNED);
        return ticket;
    }

    private Ticket resolvedTicket() {
        Ticket ticket = assignedTicket();
        ticket.start(technician, RESOLVED);
        ticket.resolve(technician, "Lamp replaced", RESOLVED);
        return ticket;
    }

    private void reopenAndResolveAgain(Ticket ticket) {
        ticket.reopen(requester, RESOLVED);
        ticket.start(technician, RESOLVED);
        ticket.resolve(technician, "Lamp replaced again", RESOLVED);
    }
}
