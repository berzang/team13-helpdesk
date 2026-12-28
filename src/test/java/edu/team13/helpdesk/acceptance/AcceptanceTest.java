package edu.team13.helpdesk.acceptance;

import com.jayway.jsonpath.JsonPath;
import edu.team13.helpdesk.ticket.domain.Category;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.persistence.TicketRepository;
import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AcceptanceTest {

    private static final String PASSWORD = "demo1234";
    private static final String SARA = "student@helpdesk.test";
    private static final String SELIN = "supervisor@helpdesk.test";
    private static final String TARIK = "tech1@helpdesk.test";
    private static final String DENIZ = "tech2@helpdesk.test";
    private static final Instant NINE_O_CLOCK = Instant.parse("2026-12-28T09:00:00Z");

    @Autowired
    MockMvc mvc;

    @Autowired
    TicketRepository tickets;

    @Autowired
    UserAccountRepository users;

    @MockitoBean
    Clock clock;

    @BeforeEach
    void itIsNineOClock() {
        when(clock.instant()).thenReturn(NINE_O_CLOCK);
    }

    @Test
    void sc01TicketIsReopenedOnceAndClosed() throws Exception {
        giveOpenTickets(TARIK, 2);

        long t1 = reportProblem("Projector in B204 does not turn on");
        ticket(t1).andExpect(jsonPath("$.status").value("NEW"));

        setPriority(t1, "HIGH")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseDeadline").value("2026-12-28T13:00:00Z"));
        assign(t1, TARIK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.technicianId").value(userId(TARIK)));
        assertThat(openTicketsOf(TARIK)).isEqualTo(3);

        action(t1, "start", TARIK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        resolve(t1, DENIZ, "Lamp replaced").andExpect(status().isForbidden());
        ticket(t1).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        resolve(t1, TARIK, "   ").andExpect(status().isBadRequest());
        ticket(t1).andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        resolve(t1, TARIK, "Lamp replaced")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Lamp replaced"));

        action(t1, "reopen", SARA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.technicianId").value(userId(TARIK)))
                .andExpect(jsonPath("$.reopenCount").value(1));

        action(t1, "start", TARIK).andExpect(status().isOk());
        resolve(t1, TARIK, "Power board replaced")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Power board replaced"));

        action(t1, "close", SARA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        assign(t1, DENIZ).andExpect(status().isConflict());
        reassign(t1, DENIZ).andExpect(status().isConflict());
        action(t1, "start", TARIK).andExpect(status().isConflict());
        resolve(t1, TARIK, "Lamp replaced").andExpect(status().isConflict());
        action(t1, "reopen", SARA).andExpect(status().isConflict());
        action(t1, "close", SARA).andExpect(status().isConflict());
        ticket(t1)
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.reopenCount").value(1));
        assertThat(openTicketsOf(TARIK)).isEqualTo(2);
    }

    @Test
    void sc02SixthOpenTicketGoesToAnotherTechnician() throws Exception {
        giveOpenTickets(TARIK, 4);
        long t5 = reportProblem("Printer jam");
        long t6 = reportProblem("No network");
        setPriority(t5, "MEDIUM").andExpect(status().isOk());
        setPriority(t6, "MEDIUM").andExpect(status().isOk());

        assign(t5, TARIK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));
        assertThat(openTicketsOf(TARIK)).isEqualTo(5);

        assign(t6, TARIK)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("technician already has 5 open tickets"));
        ticket(t6)
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.technicianId").isEmpty());

        assign(t6, DENIZ)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.technicianId").value(userId(DENIZ)));
        assertThat(openTicketsOf(TARIK)).isEqualTo(5);
        assertThat(openTicketsOf(DENIZ)).isEqualTo(1);
    }

    @Test
    void sc03DashboardShowsOverdueAndEscalatedTickets() throws Exception {
        long t7 = storeTicket("Printer jam", Instant.parse("2026-12-27T08:00:00Z"));
        long t8 = storeTicket("No network", Instant.parse("2026-12-28T05:00:00Z"));
        setPriority(t8, "HIGH").andExpect(status().isOk());
        String ticketsBefore = allTickets();

        dashboard()
                .andExpect(jsonPath("$.open").value(2))
                .andExpect(jsonPath("$.unassigned").value(2))
                .andExpect(jsonPath("$.overdue").value(1))
                .andExpect(jsonPath("$.escalated").value(0))
                .andExpect(jsonPath("$.escalatedTicketIds").isEmpty());
        assertThat(allTickets()).isEqualTo(ticketsBefore);
        ticket(t7)
                .andExpect(jsonPath("$.overdue").value(true))
                .andExpect(jsonPath("$.escalated").value(false));
        ticket(t8)
                .andExpect(jsonPath("$.responseDeadline").value("2026-12-28T09:00:00Z"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.escalated").value(false));

        when(clock.instant()).thenReturn(NINE_O_CLOCK.plusSeconds(60));
        dashboard()
                .andExpect(jsonPath("$.overdue").value(2))
                .andExpect(jsonPath("$.escalated").value(1))
                .andExpect(jsonPath("$.escalatedTicketIds.length()").value(1))
                .andExpect(jsonPath("$.escalatedTicketIds[0]").value(t8));

        assign(t8, TARIK)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.escalated").value(false));
        dashboard()
                .andExpect(jsonPath("$.open").value(2))
                .andExpect(jsonPath("$.unassigned").value(1))
                .andExpect(jsonPath("$.overdue").value(1))
                .andExpect(jsonPath("$.escalated").value(0))
                .andExpect(jsonPath("$.escalatedTicketIds").isEmpty());
    }

    private void giveOpenTickets(String technician, int count) throws Exception {
        for (int i = 0; i < count; i++) {
            long id = reportProblem("Earlier ticket");
            setPriority(id, "LOW").andExpect(status().isOk());
            assign(id, technician).andExpect(status().isOk());
        }
        assertThat(openTicketsOf(technician)).isEqualTo(count);
    }

    private long reportProblem(String title) throws Exception {
        String body = send("/api/tickets", SARA, """
                {"title": "%s", "description": "Does not work", "category": "HARDWARE", "location": "B204"}
                """.formatted(title))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long storeTicket(String title, Instant createdAt) {
        Actor requester = new Actor(userId(SARA), Role.REQUESTER);
        return tickets.save(Ticket.create(requester, title, "Does not work", Category.HARDWARE, "B204", createdAt))
                .getId();
    }

    private ResultActions setPriority(long id, String priority) throws Exception {
        return mvc.perform(put("/api/tickets/" + id + "/priority").with(httpBasic(SELIN, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"priority\": \"%s\"}".formatted(priority)));
    }

    private ResultActions assign(long id, String technician) throws Exception {
        return send("/api/tickets/" + id + "/assign", SELIN,
                "{\"technicianId\": %d}".formatted(userId(technician)));
    }

    private ResultActions reassign(long id, String technician) throws Exception {
        return send("/api/tickets/" + id + "/reassign", SELIN,
                "{\"technicianId\": %d, \"reason\": \"ill\"}".formatted(userId(technician)));
    }

    private ResultActions resolve(long id, String technician, String note) throws Exception {
        return send("/api/tickets/" + id + "/resolve", technician, "{\"note\": \"%s\"}".formatted(note));
    }

    private ResultActions action(long id, String action, String user) throws Exception {
        return mvc.perform(post("/api/tickets/" + id + "/" + action).with(httpBasic(user, PASSWORD)));
    }

    private ResultActions send(String address, String user, String body) throws Exception {
        return mvc.perform(post(address).with(httpBasic(user, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions ticket(long id) throws Exception {
        return read("/api/tickets/" + id);
    }

    private ResultActions dashboard() throws Exception {
        return read("/api/dashboard");
    }

    private String allTickets() throws Exception {
        return read("/api/tickets").andReturn().getResponse().getContentAsString();
    }

    private int openTicketsOf(String technician) throws Exception {
        String body = read("/api/technicians").andReturn().getResponse().getContentAsString();
        List<Integer> openTickets = JsonPath.read(body, "$[?(@.id == %d)].openTickets".formatted(userId(technician)));
        return openTickets.getFirst();
    }

    private ResultActions read(String address) throws Exception {
        return mvc.perform(get(address).with(httpBasic(SELIN, PASSWORD))).andExpect(status().isOk());
    }

    private long userId(String email) {
        return users.findByEmail(email).orElseThrow().getId();
    }
}
