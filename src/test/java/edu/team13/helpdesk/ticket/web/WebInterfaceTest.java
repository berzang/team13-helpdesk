package edu.team13.helpdesk.ticket.web;

import com.jayway.jsonpath.JsonPath;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WebInterfaceTest {

    private static final String PASSWORD = "demo1234";
    private static final String STUDENT = "student@helpdesk.test";
    private static final String SUPERVISOR = "supervisor@helpdesk.test";
    private static final String TECHNICIAN = "tech1@helpdesk.test";

    @Autowired
    MockMvc mvc;

    @Autowired
    UserAccountRepository users;

    @ParameterizedTest
    @ValueSource(strings = {"/index.html", "/app.js", "/style.css"})
    void pageIsPublicAndAllowsOnlyOwnScripts(String file) throws Exception {
        mvc.perform(get(file))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")));
    }

    @Test
    void startAddressShowsThePage() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(head("/")).andExpect(status().isOk());
    }

    @Test
    void failedLoginOfThePageOpensNoBrowserDialog() throws Exception {
        mvc.perform(get("/api/me").with(httpBasic(STUDENT, "wrong")).header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    @ParameterizedTest
    @CsvSource({
            "student@helpdesk.test, Sara Student, REQUESTER",
            "supervisor@helpdesk.test, Selin Supervisor, SUPERVISOR",
            "tech1@helpdesk.test, Tarik Technician, TECHNICIAN"
    })
    void meShowsNameAndRoleWithoutPassword(String email, String name, String role) throws Exception {
        mvc.perform(get("/api/me").with(httpBasic(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId(email)))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.role").value(role))
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void pageGetsTheLimitsOfTheRulesFromTheServer() throws Exception {
        mvc.perform(get("/api/rules").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxOpenTicketsPerTechnician").value(Ticket.MAX_OPEN_TICKETS_PER_TECHNICIAN))
                .andExpect(jsonPath("$.maxReopens").value(Ticket.MAX_REOPENS));
        mvc.perform(get("/app.js"))
                .andExpect(content().string(containsString("api('/api/rules')")));
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(get("/api/me").with(httpBasic(STUDENT, PASSWORD)))
                .andReturn().getRequest().getSession(false);

        mvc.perform(post("/api/logout").session(session)).andExpect(status().isNoContent());

        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void supervisorSeesTechniciansWithTheirOpenTickets() throws Exception {
        long id = createTicket();
        assign(id);

        mvc.perform(get("/api/technicians").with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Deniz Technician"))
                .andExpect(jsonPath("$[0].openTickets").value(0))
                .andExpect(jsonPath("$[1].id").value(userId(TECHNICIAN)))
                .andExpect(jsonPath("$[1].openTickets").value(1));
    }

    @Test
    void ticketAndHistoryShowNamesOfPeople() throws Exception {
        long id = createTicket();
        mvc.perform(get("/api/tickets/" + id).with(httpBasic(SUPERVISOR, PASSWORD)))
                .andExpect(jsonPath("$.requesterName").value("Sara Student"))
                .andExpect(jsonPath("$.technicianName").value(nullValue()));
        assign(id);

        mvc.perform(get("/api/tickets").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(jsonPath("$[0].requesterName").value("Sara Student"))
                .andExpect(jsonPath("$[0].technicianName").value("Tarik Technician"));
        mvc.perform(get("/api/tickets/" + id + "/history").with(httpBasic(STUDENT, PASSWORD)))
                .andExpect(jsonPath("$[0].actorId").value(userId(SUPERVISOR)))
                .andExpect(jsonPath("$[0].actorName").value("Selin Supervisor"));
    }

    @ParameterizedTest
    @ValueSource(strings = {STUDENT, TECHNICIAN})
    void onlySupervisorSeesTechnicians(String user) throws Exception {
        mvc.perform(get("/api/technicians").with(httpBasic(user, PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("only SUPERVISOR can see the technicians"));
    }

    private long createTicket() throws Exception {
        String body = mvc.perform(post("/api/tickets").with(httpBasic(STUDENT, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Printer jam", "description": "desc", "category": "HARDWARE", "location": "B204"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private void assign(long id) throws Exception {
        mvc.perform(put("/api/tickets/" + id + "/priority").with(httpBasic(SUPERVISOR, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON).content("{\"priority\": \"LOW\"}"));
        mvc.perform(post("/api/tickets/" + id + "/assign").with(httpBasic(SUPERVISOR, PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"technicianId\": " + userId(TECHNICIAN) + "}"))
                .andExpect(status().isOk());
    }

    private long userId(String email) {
        return users.findByEmail(email).orElseThrow().getId();
    }
}
