package edu.team13.helpdesk.ticket.application;

import edu.team13.helpdesk.ticket.domain.Category;
import edu.team13.helpdesk.ticket.domain.Priority;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketRuleException;
import edu.team13.helpdesk.ticket.domain.TicketStatus;
import edu.team13.helpdesk.ticket.persistence.TicketRepository;
import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import edu.team13.helpdesk.user.persistence.UserAccount;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

@SpringBootTest
class ParallelAssignmentTest {

    private static final Actor REQUESTER = new Actor(1L, Role.REQUESTER);
    private static final Actor SUPERVISOR = new Actor(3L, Role.SUPERVISOR);

    @Autowired
    TicketService service;

    @Autowired
    TicketRepository tickets;

    @Autowired
    UserAccountRepository users;

    @Autowired
    TransactionTemplate transaction;

    private final List<Long> ticketIds = new ArrayList<>();
    private long technicianId;

    @BeforeEach
    void technicianHasFourOpenTickets() {
        technicianId = users.save(new UserAccount("Parallel Technician", "parallel@helpdesk.test", "unused",
                Role.TECHNICIAN)).getId();
        for (int i = 0; i < 4; i++) {
            service.assign(prioritizedTicket(), SUPERVISOR, technicianId);
        }
    }

    @AfterEach
    void removeTestData() {
        tickets.deleteAllById(ticketIds);
        users.deleteById(technicianId);
    }

    @Test
    void secondAssignmentIsRejectedWhileFirstOneIsNotCommitted() {
        long first = prioritizedTicket();
        long second = prioritizedTicket();

        Throwable rejection = rejectionOfParallelAssignment(first, second, technicianId);

        assertThat(openTicketsOfTechnician()).isEqualTo(Ticket.MAX_OPEN_TICKETS_PER_TECHNICIAN);
        assertThat(rejection).isInstanceOf(TicketRuleException.class);
        assertThat(tickets.findById(first).orElseThrow().getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(tickets.findById(second).orElseThrow().getStatus()).isEqualTo(TicketStatus.NEW);
    }

    @Test
    void sameTicketIsAssignedOnlyOnce() {
        long ticket = prioritizedTicket();
        long otherTechnicianId = users.findByEmail("tech2@helpdesk.test").orElseThrow().getId();

        Throwable rejection = rejectionOfParallelAssignment(ticket, ticket, otherTechnicianId);

        assertThat(rejection).isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(service.history(ticket, SUPERVISOR)).hasSize(1);
        assertThat(tickets.findById(ticket).orElseThrow().getTechnicianId()).contains(technicianId);
    }

    @Test
    void reassignmentIsRejectedWhileLastFreePlaceIsTaken() {
        long otherTechnicianId = users.findByEmail("tech2@helpdesk.test").orElseThrow().getId();
        long first = prioritizedTicket();
        long second = prioritizedTicket();
        service.assign(second, SUPERVISOR, otherTechnicianId);

        Throwable rejection = rejectionWhileUncommitted(
                () -> service.assign(first, SUPERVISOR, technicianId),
                () -> service.reassign(second, SUPERVISOR, technicianId, "ill"));

        assertThat(rejection).isInstanceOf(TicketRuleException.class);
        assertThat(openTicketsOfTechnician()).isEqualTo(Ticket.MAX_OPEN_TICKETS_PER_TECHNICIAN);
        assertThat(tickets.findById(second).orElseThrow().getTechnicianId()).contains(otherTechnicianId);
    }

    @Test
    void previousTechnicianCannotStartWorkWhileTicketIsReassigned() {
        long otherTechnicianId = users.findByEmail("tech2@helpdesk.test").orElseThrow().getId();
        long ticket = prioritizedTicket();
        service.assign(ticket, SUPERVISOR, otherTechnicianId);

        Throwable rejection = rejectionWhileUncommitted(
                () -> service.reassign(ticket, SUPERVISOR, technicianId, "ill"),
                () -> service.start(ticket, new Actor(otherTechnicianId, Role.TECHNICIAN)));

        assertThat(rejection).isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(tickets.findById(ticket).orElseThrow().getStatus()).isEqualTo(TicketStatus.ASSIGNED);
        assertThat(tickets.findById(ticket).orElseThrow().getTechnicianId()).contains(technicianId);
    }

    private Throwable rejectionOfParallelAssignment(long first, long second, long secondTechnicianId) {
        return rejectionWhileUncommitted(
                () -> service.assign(first, SUPERVISOR, technicianId),
                () -> service.assign(second, SUPERVISOR, secondTechnicianId));
    }

    private Throwable rejectionWhileUncommitted(Runnable first, Runnable second) {
        CompletableFuture<Throwable> secondResult = transaction.execute(status -> {
            first.run();
            tickets.flush();
            CompletableFuture<Throwable> result = CompletableFuture.supplyAsync(() -> catchThrowable(second::run));
            waitUpToHalfASecond(result);
            return result;
        });
        return secondResult.join();
    }

    private long openTicketsOfTechnician() {
        return tickets.countByTechnicianIdAndStatusIn(technicianId,
                List.of(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS));
    }

    private long prioritizedTicket() {
        Ticket ticket = service.create(REQUESTER, "Projector broken", "Does not turn on", Category.HARDWARE, "B204");
        ticketIds.add(ticket.getId());
        service.setPriority(ticket.getId(), SUPERVISOR, Priority.MEDIUM);
        return ticket.getId();
    }

    private static void waitUpToHalfASecond(CompletableFuture<?> result) {
        result.copy().completeOnTimeout(null, 500, TimeUnit.MILLISECONDS).join();
    }
}
