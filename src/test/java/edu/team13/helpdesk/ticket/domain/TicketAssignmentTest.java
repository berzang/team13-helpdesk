package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketAssignmentTest {

    private static final Instant CREATED = Instant.parse("2026-12-22T09:00:00Z");
    private static final Instant LATER = Instant.parse("2026-12-22T10:30:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);

    @Test
    void supervisorSetsPriority() {
        Ticket ticket = newTicket();

        ticket.setPriority(supervisor, Priority.HIGH);

        assertThat(ticket.getPriority()).contains(Priority.HIGH);
    }

    @Test
    void supervisorChangesExistingPriority() {
        Ticket ticket = newTicket();
        ticket.setPriority(supervisor, Priority.LOW);

        ticket.setPriority(supervisor, Priority.HIGH);

        assertThat(ticket.getPriority()).contains(Priority.HIGH);
    }

    @Test
    void requesterCannotSetPriority() {
        Ticket ticket = newTicket();

        assertThatThrownBy(() -> ticket.setPriority(requester, Priority.HIGH))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getPriority()).isEmpty();
    }

    @Test
    void technicianCannotSetPriority() {
        Ticket ticket = newTicket();

        assertThatThrownBy(() -> ticket.setPriority(technician, Priority.HIGH))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getPriority()).isEmpty();
    }

    @Test
    void supervisorAssignsPrioritizedNewTicket() {
        Ticket ticket = prioritizedTicket();

        ticket.assign(supervisor, technician, 0, LATER);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(ticket.getTechnicianId()).contains(3L);
        assertThat(ticket.getAssignedAt()).contains(LATER);
    }

    @Test
    void cannotAssignTicketWithoutPriority() {
        Ticket ticket = newTicket();

        assertThatThrownBy(() -> ticket.assign(supervisor, technician, 0, LATER))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
        assertThat(ticket.getTechnicianId()).isEmpty();
    }

    @Test
    void onlySupervisorCanAssign() {
        Ticket ticket = prioritizedTicket();

        assertThatThrownBy(() -> ticket.assign(technician, technician, 0, LATER))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
    }

    @Test
    void cannotAssignToUserWhoIsNotTechnician() {
        Ticket ticket = prioritizedTicket();

        assertThatThrownBy(() -> ticket.assign(supervisor, requester, 0, LATER))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
    }

    @Test
    void cannotAssignTicketThatIsAlreadyAssigned() {
        Ticket ticket = prioritizedTicket();
        ticket.assign(supervisor, technician, 0, LATER);
        Actor otherTechnician = new Actor(4L, Role.TECHNICIAN);

        assertThatThrownBy(() -> ticket.assign(supervisor, otherTechnician, 0, LATER))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getTechnicianId()).contains(3L);
    }

    @Test
    void assignsWhenTechnicianHasFourOpenTickets() {
        Ticket ticket = prioritizedTicket();

        ticket.assign(supervisor, technician, 4, LATER);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
    }

    @Test
    void rejectsAssignmentWhenTechnicianHasFiveOpenTickets() {
        Ticket ticket = prioritizedTicket();

        assertThatThrownBy(() -> ticket.assign(supervisor, technician, 5, LATER))
                .isInstanceOf(TicketRuleException.class)
                .hasMessageContaining("5");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
        assertThat(ticket.getTechnicianId()).isEmpty();
    }

    private Ticket newTicket() {
        return Ticket.create(requester, "Projector broken", "Projector in B204 does not turn on",
                Category.HARDWARE, "B204", CREATED);
    }

    private Ticket prioritizedTicket() {
        Ticket ticket = newTicket();
        ticket.setPriority(supervisor, Priority.MEDIUM);
        return ticket;
    }
}
