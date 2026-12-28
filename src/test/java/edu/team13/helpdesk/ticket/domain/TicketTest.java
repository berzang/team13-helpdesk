package edu.team13.helpdesk.ticket.domain;

import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingTitle(String title) {
        assertThatThrownBy(() -> create(title, "desc", Category.HARDWARE, "B204"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("title");
    }

    @Test
    void acceptsTitleOfExactly100CharactersAfterTrimming() {
        Ticket ticket = create("  " + "a".repeat(100) + "  ", "desc", Category.HARDWARE, "B204");

        assertThat(ticket.getTitle()).hasSize(100);
    }

    @Test
    void rejectsTitleLongerThan100Characters() {
        assertThatThrownBy(() -> create("a".repeat(101), "desc", Category.HARDWARE, "B204"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("title");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingDescription(String description) {
        assertThatThrownBy(() -> create("Projector broken", description, Category.HARDWARE, "B204"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("description");
    }

    @Test
    void acceptsDescriptionOfExactly2000Characters() {
        Ticket ticket = create("Projector broken", "a".repeat(2000), Category.HARDWARE, "B204");

        assertThat(ticket.getDescription()).hasSize(2000);
    }

    @Test
    void rejectsDescriptionLongerThan2000Characters() {
        assertThatThrownBy(() -> create("Projector broken", "a".repeat(2001), Category.HARDWARE, "B204"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("description");
    }

    @Test
    void rejectsMissingCategory() {
        assertThatThrownBy(() -> create("Projector broken", "desc", null, "B204"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("category");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingLocation(String location) {
        assertThatThrownBy(() -> create("Projector broken", "desc", Category.HARDWARE, location))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("location");
    }

    @Test
    void acceptsLocationOfExactly50Characters() {
        Ticket ticket = create("Projector broken", "desc", Category.HARDWARE, "a".repeat(50));

        assertThat(ticket.getLocation()).hasSize(50);
    }

    @Test
    void rejectsLocationLongerThan50Characters() {
        assertThatThrownBy(() -> create("Projector broken", "desc", Category.HARDWARE, "a".repeat(51)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("location");
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"TECHNICIAN", "SUPERVISOR"})
    void onlyRequesterCanCreateTicket(Role role) {
        Actor staff = new Actor(9L, role);

        assertThatThrownBy(() -> Ticket.create(staff, "Projector broken", "Does not turn on",
                Category.HARDWARE, "B204", NOW))
                .isInstanceOf(NotAllowedException.class)
                .hasMessage("only REQUESTER can create tickets");
    }

    private Ticket create(String title, String description, Category category, String location) {
        return Ticket.create(requester, title, description, category, location, NOW);
    }
}
