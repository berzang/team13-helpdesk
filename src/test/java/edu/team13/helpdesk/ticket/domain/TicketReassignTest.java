package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketReassignTest {

    private static final Instant CREATED = Instant.parse("2026-12-28T09:00:00Z");
    private static final Instant ASSIGNED = Instant.parse("2026-12-28T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-28T12:00:00Z");
    private static final String NOTE = "Reassigned from Tarik to Deniz";

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);
    private final Actor otherTechnician = new Actor(4L, Role.TECHNICIAN);

    @Test
    void supervisorGivesAssignedTicketToAnotherTechnician() {
        Ticket ticket = assignedTicket();

        ticket.reassign(supervisor, otherTechnician, 0, NOW, NOTE);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(ticket.getTechnicianId()).contains(4L);
    }

    @Test
    void ticketInProgressReturnsToAssigned() {
        Ticket ticket = assignedTicket();
        ticket.start(technician, NOW);

        ticket.reassign(supervisor, otherTechnician, 0, NOW, NOTE);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        ticket.start(otherTechnician, NOW);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void previousTechnicianCanNoLongerWorkOnTicket() {
        Ticket ticket = assignedTicket();
        ticket.reassign(supervisor, otherTechnician, 0, NOW, NOTE);

        assertThatThrownBy(() -> ticket.start(technician, NOW)).isInstanceOf(NotAllowedException.class);
    }

    @Test
    void historyKeepsReassignmentAndFirstAssignmentTimeStays() {
        Ticket ticket = assignedTicket();

        ticket.reassign(supervisor, otherTechnician, 0, NOW, NOTE);

        assertThat(ticket.getHistory()).last().isEqualTo(
                new StatusChange(TicketStatus.ASSIGNED, TicketStatus.ASSIGNED, 2L, NOW, NOTE));
        assertThat(ticket.getAssignedAt()).contains(ASSIGNED);
    }

    @Test
    void newTechnicianWithFourOpenTicketsIsAcceptedAndWithFiveRejected() {
        Ticket accepted = assignedTicket();
        accepted.reassign(supervisor, otherTechnician, 4, NOW, NOTE);
        assertThat(accepted.getTechnicianId()).contains(4L);

        Ticket rejected = assignedTicket();
        assertThatThrownBy(() -> rejected.reassign(supervisor, otherTechnician, 5, NOW, NOTE))
                .isInstanceOf(TicketRuleException.class)
                .hasMessage("technician already has 5 open tickets");
        assertThat(rejected.getTechnicianId()).contains(3L);
        assertThat(rejected.getHistory()).hasSize(1);
    }

    @Test
    void rejectsSameTechnician() {
        Ticket ticket = assignedTicket();

        assertThatThrownBy(() -> ticket.reassign(supervisor, technician, 1, NOW, NOTE))
                .isInstanceOf(TicketRuleException.class)
                .hasMessage("the ticket is already assigned to this technician");
    }

    @Test
    void rejectsUserWhoIsNoTechnician() {
        Ticket ticket = assignedTicket();

        assertThatThrownBy(() -> ticket.reassign(supervisor, requester, 0, NOW, NOTE))
                .isInstanceOf(TicketRuleException.class)
                .hasMessage("tickets can only be assigned to technicians");
    }

    @Test
    void technicianCannotGiveTicketAway() {
        Ticket ticket = assignedTicket();

        assertThatThrownBy(() -> ticket.reassign(technician, otherTechnician, 0, NOW, NOTE))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getTechnicianId()).contains(3L);
    }

    @Test
    void rejectsNewAndResolvedTicket() {
        Ticket newTicket = newTicket();
        assertThatThrownBy(() -> newTicket.reassign(supervisor, technician, 0, NOW, NOTE))
                .isInstanceOf(TicketRuleException.class)
                .hasMessage("cannot reassign a ticket in status NEW");

        Ticket resolved = assignedTicket();
        resolved.start(technician, NOW);
        resolved.resolve(technician, "Lamp replaced", NOW);
        assertThatThrownBy(() -> resolved.reassign(supervisor, otherTechnician, 0, NOW, NOTE))
                .isInstanceOf(TicketRuleException.class)
                .hasMessage("cannot reassign a ticket in status RESOLVED");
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
}
