package edu.team13.helpdesk.ticket.web;

import com.jayway.jsonpath.JsonPath;
import edu.team13.helpdesk.ticket.domain.StatusChange;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.domain.TicketStatus;
import edu.team13.helpdesk.ticket.persistence.TicketRepository;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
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

    @Test
    void requesterCannotSetPriority() throws Exception {
        long id = createTicket("Projector broken");

        setPriority(id, STUDENT).andExpect(status().isForbidden());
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

    private List<Long> listedIds(String user) throws Exception {
        String body = mvc.perform(get("/api/tickets").with(httpBasic(user, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(body, "$[*].id");
        return ids.stream().map(Number::longValue).toList();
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

    private long userId(String email) {
        return users.findByEmail(email).orElseThrow().getId();
    }
}
