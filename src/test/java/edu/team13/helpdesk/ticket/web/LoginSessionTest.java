package edu.team13.helpdesk.ticket.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LoginSessionTest {

    @LocalServerPort
    int port;

    @Test
    void loginCreatesProtectedSessionThatReplacesPassword() throws Exception {
        HttpResponse<Void> login = getTickets("Authorization", basic("demo1234"));
        String cookie = login.headers().firstValue("Set-Cookie").orElseThrow();

        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(cookie).contains("HttpOnly", "SameSite=Strict");
        assertThat(getTickets("Cookie", cookie.split(";")[0]).statusCode()).isEqualTo(200);
    }

    @Test
    void wrongPasswordCreatesNoSession() throws Exception {
        HttpResponse<Void> response = getTickets("Authorization", basic("wrong"));

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
    }

    @Test
    void requestWithoutLoginCreatesNoSession() throws Exception {
        HttpResponse<Void> response = getTickets("Accept", "*/*");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("Set-Cookie")).isEmpty();
    }

    private HttpResponse<Void> getTickets(String header, String value) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/tickets"))
                .header(header, value)
                .build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.discarding());
        }
    }

    private static String basic(String password) {
        String login = "student@helpdesk.test:" + password;
        return "Basic " + Base64.getEncoder().encodeToString(login.getBytes(StandardCharsets.UTF_8));
    }
}
