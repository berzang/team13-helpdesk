# Demo and Defense (KAN-32)

| | |
| --- | --- |
| Status | **Prepared and rehearsed** with all five members on 2026-12-31 |
| Time | About 15 minutes for the demo, then a short individual defense for each member |
| Version to show | `v1.0.1` |
| Speakers | Proposal, the team confirms them at the rehearsal |

## Before the demo

1. Install the version as described in [install a release](release.md#install-a-release). Do this the day before, not in the classroom.
2. Start with an empty database: `docker compose down --volumes`, then `docker compose up --detach --no-build`.
3. When `/actuator/health` shows `UP`, run `scripts/prepare-demo.sh` in Git Bash. Tarik gets 4 open tickets, and tickets 5 and 6 wait for a technician. The script prints the request for part 3.
4. Log in as Sara, Selin and Tarik in three separate browsers or browser profiles. Two windows of the same browser share one login.
5. Open the links of parts 4 to 8 in tabs and enlarge the text.

| User | Role | Login |
| --- | --- | --- |
| Sara | Requester | `student@helpdesk.test` |
| Selin | Supervisor | `supervisor@helpdesk.test` |
| Tarik | Technician | `tech1@helpdesk.test` |

## Demo plan

| Part | Minutes | Content | Speaker |
| --- | --- | --- | --- |
| 1 | 0:00–1:30 | Client problem and scope | Moaaz |
| 2 | 1:30–5:00 | Normal workflow, live | Berzan |
| 3 | 5:00–7:00 | Limit and invalid input, live | Ali Berkay |
| 4 | 7:00–8:30 | One TDD cycle | Abdulatif |
| 5 | 8:30–10:00 | From requirement to test | Mert |
| 6 | 10:00–11:30 | CI run | Abdulatif |
| 7 | 11:30–13:30 | Requirement change, live, and process improvement | Moaaz |
| 8 | 13:30–15:00 | Release and limitations | Berzan |

### Part 1: Client problem and scope

- The client is the head of a university IT support unit. The client is **simulated**, played by Moaaz ([role card](../requirements/elicitation/simulated-client-profile.md)).
- Requests get lost in emails, everyone says their request is urgent, and tickets are closed without a solution.
- In scope: report, prioritize, assign, resolve, close or reopen, deadlines, dashboard. Not in scope: emails, attachments, university login ([SRS §1.2](../requirements/srs.md#12-scope)).

### Part 2: Normal workflow

1. **Sara** reports "Projector does not turn on", Hardware, B204. It becomes ticket 7.
2. **Selin** shows the dashboard, opens the ticket, saves the priority High and assigns it to Tarik.
3. **Tarik** presses **Start work** and resolves it with "Lamp replaced".
4. **Sara** presses **No, open it again**.
5. **Tarik** starts again and resolves it with "Power board replaced".
6. **Sara** presses **Yes, it is fixed** and shows the history: every change has a name and a time.

A page does not update by itself. Reload it after another user changed something.

### Part 3: Limit and invalid input

1. **Selin** assigns ticket 5 to Tarik. He now has 5 of 5 open tickets.
2. **Selin** opens ticket 6. Tarik cannot be selected any more.
3. The page is not the protection. Send the request that the script printed: the server answers **409** "technician already has 5 open tickets", and ticket 6 stays New.
4. **Tarik** starts ticket 1 and enters only spaces as the solution: "resolution note is required", and the ticket stays In progress.

Say: "The acceptance test [`sc02SixthOpenTicketGoesToAnotherTechnician`](../../src/test/java/edu/team13/helpdesk/acceptance/AcceptanceTest.java) checks the same case in every CI run."

### Part 4: One TDD cycle

Cycle 11 in the [TDD index](../tdd/README.md), requirement SR-18.

1. In the review of [PR #7](https://github.com/berzang/team13-helpdesk/pull/7) Abdulatif found that `close`, `reopen` and `start` showed another requester that a hidden ticket exists.
2. **RED** [`dc466f9`](https://github.com/berzang/team13-helpdesk/commit/dc466f9): [6 tests fail](../tdd/SR-18-api-actions-red.txt), because the answer is 403 or 409 instead of 404. The behavior was missing, not a class.
3. **GREEN** [`00b049e`](https://github.com/berzang/team13-helpdesk/commit/00b049e): [97 of 97 tests pass](../tdd/SR-18-api-actions-green.txt).

### Part 5: From requirement to test

Requirement **SR-06**: at most 5 open tickets for a technician.

| Step | Where |
| --- | --- |
| Source | [Interview 01](../requirements/elicitation/interview-01.md), question D2 |
| Requirement | [SR-06](../requirements/requirements.md#assignment), clarified by CR-05 in [session 02](../requirements/elicitation/interview-02.md) |
| Code | `requireFreeTechnician` in [`Ticket.java`](../../src/main/java/edu/team13/helpdesk/ticket/domain/Ticket.java), `lockTechnician` in [`TicketService.java`](../../src/main/java/edu/team13/helpdesk/ticket/application/TicketService.java) |
| Tests | `TicketAssignmentTest`, `ParallelAssignmentTest`, `AcceptanceTest.sc02…` |
| Do the tests notice a fault? | Yes: Mert changed 5 to 6 in a copy, and [6 of 187 tests failed](../testing/fault-injection.md) |

### Part 6: CI run

1. Show a [green run of main](https://github.com/berzang/team13-helpdesk/actions/workflows/ci.yml?query=branch%3Amain): tests on H2, tests on PostgreSQL, then image and smoke test. The summary shows the coverage.
2. Show the [failed run](https://github.com/berzang/team13-helpdesk/actions/runs/52620654676). Say clearly that it was a **controlled exercise**: a wrong comparison in the deadline rule. Three tests failed and no image was built.
3. Show the [corrected run](https://github.com/berzang/team13-helpdesk/actions/runs/52621575808) and the [analysis](ci-failure-analysis.md).

### Part 7: Requirement change and process improvement

**Change [CR-07](../requirements/change-log.md):** An assigned ticket was stuck when a technician was ill. The client decided that a supervisor may give it to someone else, and asked for a filter by technician and a reason ([PR #18](https://github.com/berzang/team13-helpdesk/pull/18)).

1. **Selin** opens ticket 5, chooses Deniz, enters "not available" and presses **Give to this technician**.
2. The history shows both names and the reason. **Sara** sees the names, but not the reason ([CR-08](../requirements/change-log.md), condition of the client).

**Improvement:** Pull requests waited for a fixed reviewer. Now the author asks a member who has time. The median wait fell from 8.2 to 1.1 hours, and to 0.4 hours in the last seven merged pull requests. The numbers are small, and the team also sat together on one of these days ([Kanban](kanban.md#improvements)).

### Part 8: Release and limitations

1. Show the [releases](https://github.com/berzang/team13-helpdesk/releases) and <http://localhost:8080/actuator/info>: the version is the tag, and the tag is one commit of `main`.
2. Say how to go back to an older version ([release and rollback](release.md#update-and-rollback)).
3. Name the most important [limitations](#limitations).

### If something fails

| Problem | What to do |
| --- | --- |
| A step was done wrong | Go on with another ticket; tickets 1 to 4 belong to Tarik |
| Docker does not start | `./mvnw spring-boot:run` with Java 21, then the script again. Start it once the day before, because the first start downloads libraries |
| No internet | The system runs without internet. Show the local files instead of GitHub |
| Too slow | Leave out step 4 of part 3 |

## Individual defense

The individual score has three parts: own contribution (40 %), requirements and process (30 %), tests and pipeline (30 %). Every member prepares the own row **and** the [common questions](#common-questions).

| Member | Own contribution | Must be able to explain |
| --- | --- | --- |
| Berzan Geçit | Ticket rules, API, web page, browser test, Docker, release | Why the rules are in `Ticket` and not in the service (AD-01); defect D-02 and the lock; what the release workflow checks; why the browser test is not a TDD cycle and how we know that it can fail |
| Moaaz Alhamoud | SR-13 history ([PR #3](https://github.com/berzang/team13-helpdesk/pull/3)), risk register ([PR #20](https://github.com/berzang/team13-helpdesk/pull/20)), client role, review of PR #1, #18 and #26 | Why one private method changes the status and writes the history; what Ali Berkay found missing in the test; why he asked for changes in PR #18; the two highest risks |
| Abdulatif Favaz | SR-14 and SR-15 deadline ([PR #5](https://github.com/berzang/team13-helpdesk/pull/5)), missing tests ([PR #8](https://github.com/berzang/team13-helpdesk/pull/8)), coverage in CI ([PR #12](https://github.com/berzang/team13-helpdesk/pull/12)), setup attempt ([PR #27](https://github.com/berzang/team13-helpdesk/pull/27)), many reviews | Why a ticket is not overdue exactly at the deadline; how the test controls the time; what coverage does not prove; which gap in the release guide was found |
| Mert Erten | SR-16 dashboard ([PR #6](https://github.com/berzang/team13-helpdesk/pull/6)), fault injection ([PR #21](https://github.com/berzang/team13-helpdesk/pull/21)), review of PR #5, #16 and #23 | Why a resolved ticket counts as open but not as workload; why 6 tests failed and 181 did not; why PR #6 was merged without a review and why this was wrong |
| Ali Berkay Eren | SR-18 visibility ([PR #4](https://github.com/berzang/team13-helpdesk/pull/4)), acceptance tests ([PR #19](https://github.com/berzang/team13-helpdesk/pull/19)), interviewer in session 02, review of PR #3 and #15 | Why a hidden ticket gives 404 and not 403; how the acceptance tests follow the scenarios; how the conflict markers got into PR #4 and what CI does now |

**Preparation:** Open the own pull request, read the changed lines and explain them aloud to another member without notes.

### If the instructor chooses a requirement

1. Find the ID in the [requirements register](../requirements/requirements.md): statement and source.
2. Search the ID in the [change log](../requirements/change-log.md): did it change?
3. Find the tests in the [traceability table](../requirements/requirements.md#traceability-system-requirements-to-tests).
4. Search the ID in the commits: `git log --oneline --grep=SR-15`.
5. Show the release that contains the commit: `git tag --contains 5222621`.

### Common questions

| Question | Short answer | Evidence |
| --- | --- | --- |
| Why Kanban? | Different free hours and small pieces of work; no fixed sprints were possible | [Kanban](kanban.md#why-kanban) |
| What were your limits, and did you break them? | 3 in progress, 2 in review. Yes, on 28 December three pull requests waited at the same time | [Metrics](kanban.md#metrics) |
| When does your cycle time start and end? | From the first commit to the merge | [Metrics](kanban.md#metrics) |
| What is the difference between overdue and escalated? | Both only for New tickets. Overdue: after 4, 24 or 72 hours. Escalated: High after 4 hours, Medium after 48 hours, Low never | SR-15, SR-19 |
| What does "respond" mean? | The ticket is assigned. This was unclear at first, and the client decided it | [Interview 01](../requirements/elicitation/interview-01.md), F2 |
| What happens if two supervisors assign at the same time? | The technician is locked while the tickets are counted; the same ticket is protected by its version number | [AD-04](../design/architecture.md#3-decisions-and-trade-offs), D-02 |
| Which defect taught you most? | D-02: all tests were green, but parallel requests broke the limit | [Defect log](../defects/defect-log.md) |
| Does high coverage mean that there are no defects? | No. It shows which lines ran, not whether the result was checked. Therefore we also did the fault injection | [Fault injection](../testing/fault-injection.md) |
| Did you have a real failed pipeline? | No, we made a controlled exercise and say so | [Analysis](ci-failure-analysis.md) |
| Does a rollback also change the database back? | No. The program only adds columns, and there is a backup before each change | [Data and old versions](release.md#data-and-old-versions) |
| Why did one member make most commits? | Berzan wrote the first domain rules, the API and the page. Every other member has a TDD cycle, a further card and reviews | [What did not work well](kanban.md#what-did-not-work-well) |
| Did you use AI? | Yes. Purpose, result and check are recorded for each task | [AI usage log](ai-usage-log.md) |

Do not guess. "I do not know, but I would look here" is a better answer than a wrong one.

## Limitations

| Limitation | Practical effect |
| --- | --- |
| The client is simulated | Real users could have other wishes |
| The [usability test](../testing/usability-test.md) had 5 participants and covers only reporting a problem | Three of them had to think about the category. We do not know how easy the page is for technicians and supervisors |
| The [browser test](../testing/browser-test.md) covers the main workflow in Chrome only (AD-09) | A mistake in another browser or in the layout is only found by hand |
| No HTTPS and demo passwords | For a test on one computer, not for public use |
| Sessions are kept in memory | After a restart everyone has to log in again |
| A late assignment is not shown afterwards (G-6) | The client accepted this for the first release |
| The dashboard loads all tickets | Fast with 1,000 tickets, slower with many more ([performance test](../testing/performance-test.md)) |

Update this table before the demo.

## Technical trial

On 2026-12-30 the live steps of parts 2, 3 and 7 were tried once with the release `v0.9.0` in Docker on Windows. All steps worked as described. The page was operated by a script, one user after another in one browser. This trial checks the steps, **not** the time and not the speakers, so it does not replace the rehearsal.

## Rehearsal

A second rehearsal is only needed if the first one is longer than 16 minutes or a live step fails.

| Date | Present | Version | Minutes | What went wrong | What we changed |
| --- | --- | --- | --- | --- | --- |
| 2026-12-31 | All five members, video call | not noted | 10 | Nothing | Nothing |

**Conclusion:** All eight parts were presented. The rehearsal was 5 minutes shorter than the plan. By the rule above no second rehearsal is needed.
