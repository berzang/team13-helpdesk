package edu.team13.helpdesk.ticket.web;

import edu.team13.helpdesk.ticket.domain.Category;
import edu.team13.helpdesk.ticket.domain.Priority;
import edu.team13.helpdesk.ticket.domain.Ticket;
import edu.team13.helpdesk.ticket.persistence.TicketRepository;
import edu.team13.helpdesk.user.domain.Actor;
import edu.team13.helpdesk.user.domain.Role;
import edu.team13.helpdesk.user.persistence.UserAccountRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BrowserTest {

    private static final String SARA = "student@helpdesk.test";
    private static final String SELIN = "supervisor@helpdesk.test";
    private static final String TARIK = "tech1@helpdesk.test";

    private static final Map<String, Object> WITHOUT_WARNING_ABOUT_KNOWN_PASSWORDS =
            Map.of("profile.password_manager_leak_detection", false);

    private static ChromeDriver browser;
    private static WebDriverWait wait;

    @LocalServerPort
    int port;

    @Autowired
    TicketRepository tickets;

    @Autowired
    UserAccountRepository users;

    private List<Long> ticketsBefore;

    @BeforeAll
    static void openBrowser() {
        browser = new ChromeDriver(new ChromeOptions()
                .addArguments("--headless=new", "--window-size=1280,1000", "--lang=en")
                .setExperimentalOption("prefs", WITHOUT_WARNING_ABOUT_KNOWN_PASSWORDS));
        wait = new WebDriverWait(browser, Duration.ofSeconds(10), Duration.ofMillis(100));
    }

    @AfterAll
    static void closeBrowser() {
        if (browser != null) {
            browser.quit();
        }
    }

    @BeforeEach
    void openPageWithoutLogin() {
        ticketsBefore = tickets.findAll().stream().map(Ticket::getId).toList();
        browser.get(address("/"));
        browser.manage().deleteAllCookies();
        browser.navigate().refresh();
    }

    @AfterEach
    void removeTestData() {
        tickets.findAll().stream()
                .filter(ticket -> !ticketsBefore.contains(ticket.getId()))
                .forEach(tickets::delete);
    }

    @Test
    void ticketIsReportedAssignedReopenedAndClosed() {
        logIn(SARA);
        type("title", "Projector does not turn on");
        type("description", "The lamp stays dark");
        choose("category", "Hardware");
        type("location", "B204");
        press("Send report");
        waitForMessage("Your problem was reported as ticket #");
        logOut();

        logIn(SELIN);
        openTicket("Projector does not turn on");
        choose("priority", "High");
        press("Save priority");
        waitForMessage("The priority was saved.");
        choose("technicianId", "Tarik Technician (0 of 5)");
        press("Assign");
        waitForMessage("The ticket was assigned.");
        logOut();

        resolveAsTarik("Lamp replaced");

        logIn(SARA);
        openTicket("Projector does not turn on");
        waitForText("Lamp replaced");
        press("No, open it again");
        waitForMessage("The ticket was sent back to the technician.");
        logOut();

        resolveAsTarik("Power board replaced");

        logIn(SARA);
        openTicket("Projector does not turn on");
        press("Yes, it is fixed");
        waitForMessage("Thank you. The ticket is closed.");

        assertThat(browser.findElement(By.className("actions")).getText()).contains("This ticket is closed.");
        assertThat(browser.findElements(By.cssSelector(".history li"))).extracting(WebElement::getText)
                .extracting(text -> text.lines().findFirst().orElse(""))
                .containsExactly(
                        "Reported by Sara Student (you)",
                        "New → Assigned by Selin Supervisor",
                        "Assigned → In progress by Tarik Technician",
                        "In progress → Resolved by Tarik Technician",
                        "Resolved → Assigned by Sara Student (you)",
                        "Assigned → In progress by Tarik Technician",
                        "In progress → Resolved by Tarik Technician",
                        "Resolved → Closed by Sara Student (you)");
    }

    @Test
    void technicianWithFiveOpenTicketsCannotBeChosen() {
        for (int i = 1; i <= 5; i++) {
            assignToTarik(prioritizedTicket("Ticket " + i), i - 1);
        }
        prioritizedTicket("Sixth ticket");

        logIn(SELIN);
        openTicket("Sixth ticket");

        assertThat(option("technicianId", "Tarik Technician (5 of 5)").isEnabled()).isFalse();
        assertThat(option("technicianId", "Deniz Technician (0 of 5)").isEnabled()).isTrue();
    }

    @Test
    void reasonOfHandoverIsHiddenFromTheRequester() {
        assignToTarik(prioritizedTicket("Wrong technician"), 0);
        logIn(SELIN);
        openTicket("Wrong technician");
        choose("technicianId", "Deniz Technician (0 of 5)");
        type("reason", "Tarik is ill");
        press("Give to this technician");
        waitForMessage("The ticket was given to another technician.");
        waitForText("Reason: Tarik is ill");
        logOut();

        logIn(SARA);
        openTicket("Wrong technician");

        assertThat(visible(By.className("history")).getText())
                .contains("Reassigned from Tarik Technician to Deniz Technician")
                .doesNotContain("Tarik is ill");
    }

    @Test
    void requesterIsNotToldAboutWorkBeforeItStarted() {
        assignToTarik(prioritizedTicket("Waiting ticket"), 0);
        logIn(SARA);
        openTicket("Waiting ticket");

        assertThat(visible(By.className("actions")).getText())
                .contains("A technician has your ticket but has not started yet.");
    }

    @Test
    void typedTextStaysWhenTheListChanges() {
        logIn(SARA);
        type("title", "Half written title");
        type("description", "Half written details");
        WebElement oldForm = visible(By.name("title"));

        choose("status", "Closed");
        wait.until(ExpectedConditions.stalenessOf(oldForm));

        assertThat(visible(By.name("title")).getDomProperty("value")).isEqualTo("Half written title");
        assertThat(visible(By.name("description")).getDomProperty("value")).isEqualTo("Half written details");
    }

    @Test
    void wrongPasswordShowsMessageAndKeepsLoginForm() {
        enterLogin(SARA, "wrong");

        waitForMessage("The email or password is wrong.");
        assertThat(visible(By.name("password")).isDisplayed()).isTrue();
        assertThat(browser.findElements(By.id("tickets"))).isEmpty();
    }

    @Test
    void htmlInATitleIsShownAsText() {
        String title = "<b id=\"injected\">Printer</b>";
        prioritizedTicket(title);

        logIn(SARA);

        assertThat(visible(By.linkText(title)).getText()).isEqualTo(title);
        assertThat(browser.findElements(By.id("injected"))).isEmpty();
    }

    private void resolveAsTarik(String solution) {
        logIn(TARIK);
        openTicket("Projector does not turn on");
        press("Start work");
        waitForMessage("You started to work on this ticket.");
        type("note", solution);
        press("Mark as resolved");
        waitForMessage("The ticket was resolved.");
        logOut();
    }

    private Ticket prioritizedTicket(String title) {
        Ticket ticket = Ticket.create(actor(SARA), title, "Test", Category.HARDWARE, "A101", Instant.now());
        ticket.setPriority(actor(SELIN), Priority.LOW);
        return tickets.save(ticket);
    }

    private void assignToTarik(Ticket ticket, int openTickets) {
        ticket.assign(actor(SELIN), actor(TARIK), openTickets, Instant.now());
        tickets.save(ticket);
    }

    private Actor actor(String email) {
        return users.findByEmail(email).orElseThrow().toActor();
    }

    private void logIn(String email) {
        enterLogin(email, "demo1234");
        visible(By.id("tickets"));
    }

    private void enterLogin(String email, String password) {
        type("email", email);
        type("password", password);
        press("Log in");
    }

    private void logOut() {
        press("Log out");
        visible(By.name("password"));
    }

    private void openTicket(String title) {
        visible(By.linkText(title)).click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("h1"), title));
    }

    private void type(String name, String text) {
        visible(By.name(name)).sendKeys(text);
    }

    private void choose(String name, String text) {
        new Select(visible(By.name(name))).selectByVisibleText(text);
    }

    private WebElement option(String name, String text) {
        return new Select(visible(By.name(name))).getOptions().stream()
                .filter(option -> option.getText().equals(text))
                .findFirst()
                .orElseThrow();
    }

    private void press(String button) {
        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//button[normalize-space()='" + button + "']"))).click();
    }

    private void waitForMessage(String text) {
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("message"), text));
    }

    private void waitForText(String text) {
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.id("view"), text));
    }

    private WebElement visible(By element) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(element));
    }

    private String address(String path) {
        return "http://localhost:" + port + path;
    }
}
