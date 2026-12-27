package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TicketWorkflowTest {

    private static final Instant CREATED = Instant.parse("2026-12-22T09:00:00Z");
    private static final Instant ASSIGNED = Instant.parse("2026-12-22T10:00:00Z");
    private static final Instant RESOLVED = Instant.parse("2026-12-22T12:00:00Z");

    private final Actor requester = new Actor(1L, Role.REQUESTER);
    private final Actor supervisor = new Actor(2L, Role.SUPERVISOR);
    private final Actor technician = new Actor(3L, Role.TECHNICIAN);
    private final Actor otherTechnician = new Actor(4L, Role.TECHNICIAN);

    @Test
    void assignedTechnicianStartsWork() {
        Ticket ticket = assignedTicket();

        ticket.start(technician, ASSIGNED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void otherTechnicianCannotStartWork() {
        Ticket ticket = assignedTicket();

        assertThatThrownBy(() -> ticket.start(otherTechnician, ASSIGNED))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
    }

    @Test
    void cannotStartTicketThatIsNotAssigned() {
        Ticket ticket = newTicket();

        assertThatThrownBy(() -> ticket.start(technician, ASSIGNED))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
    }

    @Test
    void assignedTechnicianResolvesWithNote() {
        Ticket ticket = inProgressTicket();

        ticket.resolve(technician, "  Lamp replaced  ", RESOLVED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
        assertThat(ticket.getResolutionNote()).contains("Lamp replaced");
        assertThat(ticket.getResolvedAt()).contains(RESOLVED);
    }

    @Test
    void otherTechnicianCannotResolve() {
        Ticket ticket = inProgressTicket();

        assertThatThrownBy(() -> ticket.resolve(otherTechnician, "Lamp replaced", RESOLVED))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void supervisorCannotResolve() {
        Ticket ticket = inProgressTicket();

        assertThatThrownBy(() -> ticket.resolve(supervisor, "Lamp replaced", RESOLVED))
                .isInstanceOf(NotAllowedException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void cannotResolveWithoutNote(String note) {
        Ticket ticket = inProgressTicket();

        assertThatThrownBy(() -> ticket.resolve(technician, note, RESOLVED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("resolution note");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getResolutionNote()).isEmpty();
    }

    @Test
    void acceptsNoteOfExactly1000Characters() {
        Ticket ticket = inProgressTicket();

        ticket.resolve(technician, "a".repeat(1000), RESOLVED);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    }

    @Test
    void rejectsNoteLongerThan1000Characters() {
        Ticket ticket = inProgressTicket();

        assertThatThrownBy(() -> ticket.resolve(technician, "a".repeat(1001), RESOLVED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("resolution note");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void cannotResolveTicketThatIsNotInProgress() {
        Ticket ticket = assignedTicket();

        assertThatThrownBy(() -> ticket.resolve(technician, "Lamp replaced", RESOLVED))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ASSIGNED);
    }

    @Test
    void cannotResolveNewTicket() {
        Ticket ticket = newTicket();

        assertThatThrownBy(() -> ticket.resolve(technician, "Lamp replaced", RESOLVED))
                .isInstanceOf(TicketRuleException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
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

    private Ticket inProgressTicket() {
        Ticket ticket = assignedTicket();
        ticket.start(technician, ASSIGNED);
        return ticket;
    }
}
