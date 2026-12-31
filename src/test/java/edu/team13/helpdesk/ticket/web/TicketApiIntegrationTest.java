package edu.team13.helpdesk.ticket.web;

import com.jayway.jsonpath.JsonPath;
import edu.team13.helpdesk.ticket.domain.Category;
import edu.team13.helpdesk.ticket.domain.StatusChange;
import edu.team13.helpdesk.ticket.domain.Priority;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketStatus;
import edu.team13.helpdesk.ticket.persistence.TicketRepository;
import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketApiIntegrationTest {

    private static final String PASSWORD = "demo1234";
    private static final String STUDENT = "student@helpdesk.test";
    private static final String OTHER_REQUESTER = "staff@helpdesk.test";
    private static final String SUPERVISOR = "supervisor@helpdesk.test";
    private static final String TECHNICIAN = "tech1@helpdesk.test";
    private static final String OTHER_TECHNICIAN = "tech2@helpdesk.test";

    @Autowired
    MockMvc mvc;

    @Autowired
    TicketRepository tickets;

    @Autowired
    UserAccountRepository users;

    @Autowired
    EntityManager entityManager;

    @Test
    void rejectsRequestWithoutLogin() throws Exception {
        mvc.perform(get("/api/tickets")).andExpect(status().isUnauthorized());
    }

    @Test
    void sessionOfFirstRequestReplacesPasswordCheck() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(get("/api/tickets")
                        .with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);

        assertThat(session).isNotNull();
        mvc.perform(get("/api/tickets").session(session)).andExpect(status().isOk());
    }

    @Test
    void healthCheckIsPublic() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void requesterCreatesTicketThatIsStored() throws Exception {
        long id = createTicket("Projector broken");

        mvc.perform(get("/api/tickets/" + id).with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Projector broken"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.requesterId").value(userId(STUDENT)));
        assertThat(tickets.findById(id)).isPresent();
    }

    @ParameterizedTest
    @ValueSource(strings = {TECHNICIAN, SUPERVISOR})
    void onlyRequesterAccountsCanCreateTickets(String user) throws Exception {
        long before = tickets.count();

        mvc.perform(post("/api/tickets").with(httpBasic(user, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Printer jam", "description": "desc", "category": "HARDWARE", "location": "B204"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("only REQUESTER can create tickets"));
        assertThat(tickets.count()).isEqualTo(before);
    }

    @Test
    void rejectsInvalidTicketWithBadRequest() throws Exception {
        long before = tickets.count();

        mvc.perform(post("/api/tickets").with(httpBasic(STUDENT, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "  ", "description": "desc", "category": "HARDWARE", "location": "B204"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("title is required"));
        assertThat(tickets.count()).isEqualTo(before);
    }

    @Test
    void rejectsUnknownCategoryWithClearMessage() throws Exception {
        long before = tickets.count();

        mvc.perform(post("/api/tickets").with(httpBasic(STUDENT, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Printer jam", "description": "desc", "category": "PRINTER", "location": "B204"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("category must be one of: HARDWARE, SOFTWARE, NETWORK, ACCOUNT"));
        assertThat(tickets.count()).isEqualTo(before);
    }

    @Test
    void rejectsUnknownPriorityWithClearMessage() throws Exception {
        long id = createTicket("Projector broken");

        mvc.perform(put("/api/tickets/" + id + "/priority").with(httpBasic(SUPERVISOR, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"priority": "URGENT"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("priority must be one of: LOW, MEDIUM, HIGH"));
        assertThat(tickets.findById(id).orElseThrow().getPriority()).isEmpty();
    }

    @Test
    void rejectsMalformedJsonWithClearMessage() throws Exception {
        long before = tickets.count();

        mvc.perform(post("/api/tickets").with(httpBasic(STUDENT, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Printer jam\", "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("request body is not valid JSON"));
        assertThat(tickets.count()).isEqualTo(before);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {}                        | technicianId is required
            {"technicianId": null}    | technicianId is required
            {"technicianId": "abc"}   | technicianId has an invalid value
            """)
    void rejectsAssignmentWithoutValidTechnicianIdWithClearMessage(String body, String message) throws Exception {
        long id = createTicket("Projector broken");
        setPriority(id, SUPERVISOR).andExpect(status().isOk());

        mvc.perform(post("/api/tickets/" + id + "/assign").with(httpBasic(SUPERVISOR, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(message));
        assertThat(tickets.findById(id).orElseThrow().getStatus()).isEqualTo(TicketStatus.NEW);
    }

    @ParameterizedTest
    @CsvSource({"/api/tickets/abc, id has an invalid value", "/api/tickets?page=abc, page has an invalid value"})
    void rejectsTextInsteadOfNumberInAddressWithClearMessage(String address, String message) throws Exception {
        mvc.perform(get(address).with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(message));
    }

    @Test
    void rejectsListInsteadOfObjectWithClearMessage() throws Exception {
        mvc.perform(post("/api/tickets").with(httpBasic(STUDENT, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("request body must be a JSON object"));
    }

    @ParameterizedTest
    @ValueSource(strings = {STUDENT, TECHNICIAN})
    void assignmentByOtherRolesDoesNotRevealWhichUsersExist(String user) throws Exception {
        long id = createTicket("Projector broken");

        mvc.perform(post("/api/tickets/" + id + "/assign").with(httpBasic(user, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\": 999999}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("only SUPERVISOR can assign tickets"));
    }

    @Test
    void requesterCannotSetPriority() throws Exception {
        long id = createTicket("Projector broken");

        setPriority(id, STUDENT).andExpect(status().isForbidden());
    }

    @Test
    void priorityOfClosedTicketReturnsConflict() throws Exception {
        Ticket ticket = resolvedTicket();
        ticket.close(actor(STUDENT, Role.REQUESTER), Instant.now());
        long id = tickets.save(ticket).getId();

        setPriority(id, SUPERVISOR)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("cannot change the priority of a ticket in status CLOSED"));
        mvc.perform(get("/api/tickets/" + id).with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(jsonPath("$.priority").value("LOW"));
    }

    @Test
    void unknownTicketReturnsNotFound() throws Exception {
        mvc.perform(get("/api/tickets/999999").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isNotFound());
    }

    @Test
    void ticketGoesThroughWholeLifecycle() throws Exception {
        long id = createTicket("Projector broken");

        setPriority(id, SUPERVISOR).andExpect(jsonPath("$.priority").value("HIGH"));
        assign(id).andExpect(jsonPath("$.status").value("ASSIGNED"));
        mvc.perform(post("/api/tickets/" + id + "/start").with(httpBasic(TECHNICIAN, PASSWORD)))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mvc.perform(post("/api/tickets/" + id + "/resolve").with(httpBasic(TECHNICIAN, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"note": "Lamp replaced"}
                                """))
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Lamp replaced"));
        mvc.perform(post("/api/tickets/" + id + "/close").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void statusHistoryIsStoredInDatabase() throws Exception {
        Instant before = Instant.now();
        long id = createTicket("Projector broken");
        setPriority(id, SUPERVISOR).andExpect(status().isOk());
        assign(id).andExpect(status().isOk());
        mvc.perform(post("/api/tickets/" + id + "/start").with(httpBasic(TECHNICIAN, PASSWORD)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/tickets/" + id + "/resolve").with(httpBasic(TECHNICIAN, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"note": "Lamp replaced"}
                                """))
                .andExpect(status().isOk());
        mvc.perform(post("/api/tickets/" + id + "/close").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();
        Ticket reloaded = tickets.findById(id).orElseThrow();

        assertThat(reloaded.getHistory()).extracting(StatusChange::from).containsExactly(
                TicketStatus.NEW, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED);
        assertThat(reloaded.getHistory()).extracting(StatusChange::at)
                .allSatisfy(at -> assertThat(at).isBetween(before, Instant.now()));
        assertThat(reloaded.getHistory()).extracting(StatusChange::to).containsExactly(
                TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.CLOSED);
        assertThat(reloaded.getHistory()).extracting(StatusChange::actorId).containsExactly(
                userId(SUPERVISOR), userId(TECHNICIAN), userId(TECHNICIAN), userId(STUDENT));
        assertThat(reloaded.getHistory().get(2).note()).isEqualTo("Lamp replaced");
    }

    @Test
    void rejectsSixthOpenTicketForTechnicianWithConflict() throws Exception {
        for (int i = 1; i <= 5; i++) {
            long id = createTicket("Ticket " + i);
            setPriority(id, SUPERVISOR);
            assign(id).andExpect(status().isOk());
        }
        long sixth = createTicket("Ticket 6");
        setPriority(sixth, SUPERVISOR);

        assign(sixth)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("technician already has 5 open tickets"));
        mvc.perform(get("/api/tickets/" + sixth).with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(jsonPath("$.status").value("NEW"));
    }

    @Test
    void reopenedTicketReturnsToTechnicianWhoAlreadyHasFiveOpenTickets() throws Exception {
        long resolved = tickets.save(resolvedTicket()).getId();
        for (int i = 0; i < 5; i++) {
            long id = createTicket("Ticket " + i);
            setPriority(id, SUPERVISOR).andExpect(status().isOk());
            assign(id).andExpect(status().isOk());
        }

        mvc.perform(post("/api/tickets/" + resolved + "/reopen").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.technicianId").value(userId(TECHNICIAN)));
        mvc.perform(get("/api/dashboard").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(jsonPath("$.openPerTechnician['" + userId(TECHNICIAN) + "']").value(6));
    }

    @Test
    void supervisorReassignsTicketInProgressAndHistoryNamesBothTechnicians() throws Exception {
        long id = createTicket("Projector broken");
        setPriority(id, SUPERVISOR).andExpect(status().isOk());
        assign(id).andExpect(status().isOk());
        mvc.perform(post("/api/tickets/" + id + "/start").with(httpBasic(TECHNICIAN, PASSWORD)))
                .andExpect(status().isOk());

        reassign(id, SUPERVISOR, "{\"technicianId\": " + userId(OTHER_TECHNICIAN) + ", \"reason\": \"Tarik is ill\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.technicianName").value("Deniz Technician"));
        mvc.perform(get("/api/tickets/" + id + "/history").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(jsonPath("$[2].from").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[2].to").value("ASSIGNED"))
                .andExpect(jsonPath("$[2].note").value(
                        "Reassigned from Tarik Technician to Deniz Technician. Reason: Tarik is ill"));
        mvc.perform(post("/api/tickets/" + id + "/resolve").with(httpBasic(TECHNICIAN, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\": \"done\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void requesterSeesHandoverAndSolutionButNotTheReason() throws Exception {
        long id = createTicket("Projector broken");
        setPriority(id, SUPERVISOR).andExpect(status().isOk());
        assign(id).andExpect(status().isOk());
        reassign(id, SUPERVISOR, "{\"technicianId\": " + userId(OTHER_TECHNICIAN) + ", \"reason\": \"Tarik is ill\"}")
                .andExpect(status().isOk());
        mvc.perform(post("/api/tickets/" + id + "/start").with(httpBasic(OTHER_TECHNICIAN, PASSWORD)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/tickets/" + id + "/resolve").with(httpBasic(OTHER_TECHNICIAN, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\": \"Fixed. Reason: old lamp\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/tickets/" + id + "/history").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[1].note").value("Reassigned from Tarik Technician to Deniz Technician"))
                .andExpect(jsonPath("$[3].note").value("Fixed. Reason: old lamp"));
        for (String staff : List.of(TECHNICIAN, OTHER_TECHNICIAN, SUPERVISOR)) {
            mvc.perform(get("/api/tickets/" + id + "/history").with(httpBasic(staff, PASSWORD)))
                    .andExpect(jsonPath("$[1].note").value(
                            "Reassigned from Tarik Technician to Deniz Technician. Reason: Tarik is ill"));
        }
    }

    @Test
    void reassignmentChecksRoleAndTechnicianLikeAssignment() throws Exception {
        long id = createTicket("Projector broken");
        setPriority(id, SUPERVISOR).andExpect(status().isOk());
        assign(id).andExpect(status().isOk());

        reassign(id, TECHNICIAN, "{\"technicianId\": 999999}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("only SUPERVISOR can reassign tickets"));
        reassign(id, SUPERVISOR, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("technicianId is required"));
        reassign(id, SUPERVISOR, "{\"technicianId\": 999999}").andExpect(status().isNotFound());
        reassign(id, SUPERVISOR, "{\"technicianId\": " + userId(OTHER_TECHNICIAN) + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("reason is required"));
        reassign(id, OTHER_REQUESTER, "{\"technicianId\": 1}").andExpect(status().isNotFound());
    }

    @Test
    void requesterCannotOpenTicketOfAnotherRequester() throws Exception {
        long id = createTicket("Projector broken");

        mvc.perform(get("/api/tickets/" + id).with(httpBasic(OTHER_REQUESTER, PASSWORD)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("ticket " + id + " not found"));
    }

    @ParameterizedTest
    @CsvSource({"PUT, priority", "POST, assign", "POST, start", "POST, resolve", "POST, reopen", "POST, close"})
    void actionOnTicketOfAnotherRequesterReturnsNotFound(String method, String action) throws Exception {
        long id = createTicket("Projector broken");

        mvc.perform(request(HttpMethod.valueOf(method), "/api/tickets/" + id + "/" + action)
                        .with(httpBasic(OTHER_REQUESTER, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"priority": "HIGH", "technicianId": %d, "note": "Done"}
                                """.formatted(userId(TECHNICIAN))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("ticket " + id + " not found"));
    }

    @Test
    void requesterListContainsOnlyOwnTickets() throws Exception {
        long foreign = createTicket("Projector broken");
        long own = createTicket(OTHER_REQUESTER, "Printer jam");

        assertThat(listedIds(OTHER_REQUESTER)).contains(own).doesNotContain(foreign);
    }

    @Test
    void technicianAndSupervisorSeeTicketsOfAllRequesters() throws Exception {
        long first = createTicket("Projector broken");
        long second = createTicket(OTHER_REQUESTER, "Printer jam");

        assertThat(listedIds(TECHNICIAN)).contains(first, second);
        assertThat(listedIds(SUPERVISOR)).contains(first, second);
        mvc.perform(get("/api/tickets/" + first).with(httpBasic(TECHNICIAN, PASSWORD))).andExpect(status().isOk());
    }

    @Test
    void historyListsStatusChangesInOrder() throws Exception {
        long id = createTicket("Projector broken");
        setPriority(id, SUPERVISOR).andExpect(status().isOk());
        assign(id).andExpect(status().isOk());
        mvc.perform(post("/api/tickets/" + id + "/start").with(httpBasic(TECHNICIAN, PASSWORD)))
                .andExpect(status().isOk());

        mvc.perform(get("/api/tickets/" + id + "/history").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].from").value("NEW"))
                .andExpect(jsonPath("$[0].to").value("ASSIGNED"))
                .andExpect(jsonPath("$[0].actorId").value(userId(SUPERVISOR)))
                .andExpect(jsonPath("$[0].at").isNotEmpty())
                .andExpect(jsonPath("$[1].to").value("IN_PROGRESS"))
                .andExpect(jsonPath("$[1].actorId").value(userId(TECHNICIAN)));
    }

    @Test
    void historyOfAnotherRequesterReturnsNotFound() throws Exception {
        long id = createTicket("Projector broken");

        mvc.perform(get("/api/tickets/" + id + "/history").with(httpBasic(OTHER_REQUESTER, PASSWORD)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("ticket " + id + " not found"));
    }

    @Test
    void ticketShowsResponseDeadlineOfItsPriority() throws Exception {
        Instant createdAt = Instant.parse("2026-12-01T08:00:00Z");
        long id = storeTicket("Projector broken", createdAt);

        mvc.perform(get("/api/tickets/" + id).with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(jsonPath("$.responseDeadline").value("2026-12-02T08:00:00Z"));
        setPriority(id, SUPERVISOR)
                .andExpect(jsonPath("$.responseDeadline").value("2026-12-01T12:00:00Z"));
    }

    @Test
    void onlyUnansweredTicketAfterItsDeadlineIsOverdue() throws Exception {
        long late = storeTicket("Projector broken", Instant.now().minus(Duration.ofHours(25)));
        long inTime = storeTicket("Printer jam", Instant.now().minus(Duration.ofHours(23)));

        mvc.perform(get("/api/tickets/" + late).with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(jsonPath("$.overdue").value(true));
        mvc.perform(get("/api/tickets/" + inTime).with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(jsonPath("$.overdue").value(false));
    }

    @Test
    void dashboardShowsCountsToSupervisor() throws Exception {
        storeTicket("Projector broken", Instant.now().minus(Duration.ofHours(25)));
        createTicket("Printer jam");
        long assigned = createTicket("No network");
        setPriority(assigned, SUPERVISOR).andExpect(status().isOk());
        assign(assigned).andExpect(status().isOk());

        mvc.perform(get("/api/dashboard").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(3))
                .andExpect(jsonPath("$.unassigned").value(2))
                .andExpect(jsonPath("$.overdue").value(1))
                .andExpect(jsonPath("$.openPerTechnician['" + userId(TECHNICIAN) + "']").value(1));
    }

    @Test
    void escalatedTicketIsShownInTicketAndOnDashboard() throws Exception {
        long urgent = storeTicket("Projector broken", Instant.now().minus(Duration.ofHours(5)));
        setPriority(urgent, SUPERVISOR).andExpect(jsonPath("$.escalated").value(true));
        long late = storeTicket("Printer jam", Instant.now().minus(Duration.ofHours(25)));

        mvc.perform(get("/api/tickets/" + late).with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(jsonPath("$.overdue").value(true))
                .andExpect(jsonPath("$.escalated").value(false));
        mvc.perform(get("/api/dashboard").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(jsonPath("$.overdue").value(2))
                .andExpect(jsonPath("$.escalated").value(1));

        assign(urgent).andExpect(jsonPath("$.escalated").value(false));
        mvc.perform(get("/api/dashboard").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(jsonPath("$.escalated").value(0));
    }

    @Test
    void dashboardListsEscalatedTicketsOldestFirst() throws Exception {
        long fiveHoursOld = storeTicket("Projector broken", Instant.now().minus(Duration.ofHours(5)));
        setPriority(fiveHoursOld, SUPERVISOR).andExpect(status().isOk());
        long threeDaysOld = storeTicket("Printer jam", Instant.now().minus(Duration.ofDays(3)));
        storeTicket("No network", Instant.now().minus(Duration.ofHours(25)));

        mvc.perform(get("/api/dashboard").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(jsonPath("$.escalated").value(2))
                .andExpect(jsonPath("$.escalatedTicketIds.length()").value(2))
                .andExpect(jsonPath("$.escalatedTicketIds[0]").value(threeDaysOld))
                .andExpect(jsonPath("$.escalatedTicketIds[1]").value(fiveHoursOld));
    }

    @ParameterizedTest
    @ValueSource(strings = {STUDENT, TECHNICIAN})
    void dashboardIsForbiddenForOtherRoles(String user) throws Exception {
        mvc.perform(get("/api/dashboard").with(httpBasic(user, PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void listReturnsTwentyNewestTicketsByDefault() throws Exception {
        List<Long> ids = storeTickets(21);

        mvc.perform(get("/api/tickets").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "21"));
        assertThat(listedIds(SUPERVISOR)).isEqualTo(ids.reversed().subList(0, 20));
    }

    @Test
    void listReturnsRequestedPage() throws Exception {
        List<Long> ids = storeTickets(5);

        mvc.perform(get("/api/tickets?page=2&size=2").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "5"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ids.getFirst()));
    }

    @Test
    void totalCountOfRequesterContainsOnlyOwnTickets() throws Exception {
        storeTickets(3);
        createTicket(OTHER_REQUESTER, "Printer jam");

        mvc.perform(get("/api/tickets").with(httpBasic(OTHER_REQUESTER, PASSWORD)))
                .andExpect(header().string("X-Total-Count", "1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101"})
    void rejectsInvalidPage(String query) throws Exception {
        mvc.perform(get("/api/tickets?" + query).with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("page must be at least 0 and size must be between 1 and 100"));
    }

    @Test
    void technicianListsOnlyTicketsAssignedToThem() throws Exception {
        long mine = createTicket("Projector broken");
        setPriority(mine, SUPERVISOR).andExpect(status().isOk());
        assign(mine).andExpect(status().isOk());
        createTicket("Printer jam");

        mvc.perform(get("/api/tickets?mine=true").with(httpBasic(TECHNICIAN, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", "1"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(mine));
        mvc.perform(get("/api/tickets?mine=true").with(httpBasic("tech2@helpdesk.test", PASSWORD)))
                .andExpect(header().string("X-Total-Count", "0"));
    }

    @Test
    void listIsFilteredByStatus() throws Exception {
        long assigned = createTicket("Projector broken");
        setPriority(assigned, SUPERVISOR).andExpect(status().isOk());
        assign(assigned).andExpect(status().isOk());
        long waiting = createTicket("Printer jam");

        mvc.perform(get("/api/tickets?status=NEW").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(header().string("X-Total-Count", "1"))
                .andExpect(jsonPath("$[0].id").value(waiting));
        mvc.perform(get("/api/tickets?status=ASSIGNED").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(header().string("X-Total-Count", "1"))
                .andExpect(jsonPath("$[0].id").value(assigned));
    }

    @Test
    void supervisorListsActiveTicketsOfOneTechnician() throws Exception {
        long assigned = createTicket("Projector broken");
        setPriority(assigned, SUPERVISOR).andExpect(status().isOk());
        assign(assigned).andExpect(status().isOk());
        tickets.save(resolvedTicket());
        createTicket("Printer jam");

        mvc.perform(get("/api/tickets?technicianId=" + userId(TECHNICIAN)).with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(header().string("X-Total-Count", "2"));
        mvc.perform(get("/api/tickets?active=true&technicianId=" + userId(TECHNICIAN))
                        .with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(header().string("X-Total-Count", "1"))
                .andExpect(jsonPath("$[0].id").value(assigned));
        mvc.perform(get("/api/tickets?technicianId=" + userId(OTHER_TECHNICIAN))
                        .with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(header().string("X-Total-Count", "0"));
    }

    @Test
    void technicianFilterNeverShowsTicketsOfOtherRequesters() throws Exception {
        long id = createTicket("Projector broken");
        setPriority(id, SUPERVISOR).andExpect(status().isOk());
        assign(id).andExpect(status().isOk());

        mvc.perform(get("/api/tickets?technicianId=" + userId(TECHNICIAN)).with(httpBasic(OTHER_REQUESTER, PASSWORD)))
                .andExpect(header().string("X-Total-Count", "0"));
    }

    @Test
    void statusFilterNeverShowsTicketsOfOtherRequesters() throws Exception {
        createTicket(OTHER_REQUESTER, "Printer jam");

        mvc.perform(get("/api/tickets?status=NEW").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(header().string("X-Total-Count", "0"));
    }

    @Test
    void rejectsUnknownStatusFilterWithClearMessage() throws Exception {
        mvc.perform(get("/api/tickets?status=LOST").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "status must be one of: NEW, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED"));
    }

    private List<Long> listedIds(String user) throws Exception {
        String body = mvc.perform(get("/api/tickets").with(httpBasic(user, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(body, "$[*].id");
        return ids.stream().map(Number::longValue).toList();
    }

    private List<Long> storeTickets(int count) {
        Instant first = Instant.parse("2026-12-01T08:00:00Z");
        return IntStream.range(0, count)
                .mapToObj(i -> storeTicket("Ticket " + i, first.plusSeconds(i)))
                .toList();
    }

    private long storeTicket(String title, Instant createdAt) {
        Actor requester = new Actor(userId(STUDENT), Role.REQUESTER);
        return tickets.save(Ticket.create(requester, title, "Does not turn on", Category.HARDWARE, "B204", createdAt))
                .getId();
    }

    private Ticket resolvedTicket() {
        Instant now = Instant.now();
        Actor supervisor = actor(SUPERVISOR, Role.SUPERVISOR);
        Actor technician = actor(TECHNICIAN, Role.TECHNICIAN);
        Ticket ticket = Ticket.create(actor(STUDENT, Role.REQUESTER), "Projector broken", "Does not turn on",
                Category.HARDWARE, "B204", now);
        ticket.setPriority(supervisor, Priority.LOW);
        ticket.assign(supervisor, technician, 0, now);
        ticket.start(technician, now);
        ticket.resolve(technician, "Lamp replaced", now);
        return ticket;
    }

    private Actor actor(String email, Role role) {
        return new Actor(userId(email), role);
    }

    private long createTicket(String title) throws Exception {
        return createTicket(STUDENT, title);
    }

    private long createTicket(String user, String title) throws Exception {
        String body = mvc.perform(post("/api/tickets").with(httpBasic(user, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "%s", "description": "Does not turn on", "category": "HARDWARE", "location": "B204"}
                                """.formatted(title)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions setPriority(long id, String user) throws Exception {
        return mvc.perform(put("/api/tickets/" + id + "/priority").with(httpBasic(user, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"priority": "HIGH"}
                        """));
    }

    private ResultActions assign(long id) throws Exception {
        return mvc.perform(post("/api/tickets/" + id + "/assign").with(httpBasic(SUPERVISOR, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"technicianId": %d}
                        """.formatted(userId(TECHNICIAN))));
    }

    private ResultActions reassign(long id, String user, String body) throws Exception {
        return mvc.perform(post("/api/tickets/" + id + "/reassign").with(httpBasic(user, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private long userId(String email) {
        return users.findByEmail(email).orElseThrow().getId();
    }
}
