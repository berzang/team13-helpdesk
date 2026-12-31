# Final Report – IT Help Desk

| | |
| --- | --- |
| Team | 13: Berzan Geçit, Moaaz Alhamoud, Abdulatif Favaz, Ali Berkay Eren, Mert Erten |
| Topic | 4, IT Help Desk and Service Request Workflow |
| Method | Kanban |
| Status | **Draft of 2026-12-31.** Parts marked **Open** are filled in when the result exists |
| Evidence | [Evidence index](evidence-index.md) |

## 1. Product and scope

At a university, problems with computers, networks and projectors are reported by email, by phone or in person. Nobody sees which problems are still open. Our client is the head of the IT support unit. The client is simulated: Moaaz Alhamoud played the role in three sessions and in the review of pull request 18.

The product is a web application with a REST API and a database. It has six core capabilities:

1. Requesters report a problem and see their own tickets.
2. A supervisor sets the priority and assigns a technician. A technician has at most 5 open tickets.
3. Technicians start and resolve a ticket. A solution note is required.
4. The requester confirms the solution or reopens the ticket, at most twice.
5. Every status change is stored with person and time.
6. The dashboard shows open, unassigned, overdue and escalated tickets.

**Not included:** email notifications, file attachments, university login, reports as files, and a list of tickets that were answered late. The client agreed to leave out the last one. The details are in the [SRS](requirements/srs.md).

## 2. Requirements and models

We used two elicitation techniques: a [document analysis](requirements/elicitation/document-analysis-01.md) of how other universities run their help desks and three sessions with the client ([session 01](requirements/elicitation/interview-01.md), [session 02](requirements/elicitation/interview-02.md), [session 03](requirements/elicitation/interview-03.md)). Session 03 was held after the client had used the product.

| Result | Where |
| --- | --- |
| 7 user requirements, 23 system requirements and 4 measurable non-functional requirements, each with source, reason, priority, status and test | [Requirements register](requirements/requirements.md) |
| Two form-based specifications, one decision table and three scenarios with exceptions | [SRS](requirements/srs.md) |
| Use case, class and state diagram and two sequence diagrams, both with failure paths | [UML models](design/uml.md) |

**An unclear word:** "respond" could mean the first contact, the assignment or the solution. In session 01 the client accepted that it means the assignment, and all deadlines use this definition.

The life of a ticket is the center of the product. Every arrow is a rule with tests, and every other change is rejected:

![State diagram of a ticket](design/diagrams/state.png)

## 3. Important decisions

| Decision | Reason | Price |
| --- | --- | --- |
| The rules are inside the class `Ticket` | One place for each rule, fast tests without a server | The class grows with every rule |
| The technician is locked while an assignment is checked | 20 parallel requests accepted 6 tickets instead of 5 (defect D-02) | Assignments to the same technician wait for each other |
| The login starts a session | Checking the password in every request was too slow: 2,286 ms instead of the allowed 500 ms | Sessions are lost after a restart |
| All tests run on H2 and on PostgreSQL | Differences between the databases are found early | The pipeline takes longer |
| Web page without a framework | No second build, no additional libraries | More own code. The browser test covers the main workflow in Chrome only |

All nine decisions with their alternatives are in the [architecture](design/architecture.md#3-decisions-and-trade-offs).

## 4. Process

We used Kanban because the members had time at different hours. At most 3 cards may be in progress and 2 in review.

The bottleneck was the review. Two improvements have numbers from before and after:

| Improvement | Before (PR 1–7) | After (PR 8–21) |
| --- | --- | --- |
| Ask the reviewer who has time now | Median wait 8.2 hours | Median wait 1.1 hours |
| CI rejects files with conflict markers | 1 of 7 pull requests had markers | 0 of 14 |

The median cycle time fell from 12.6 to 1.4 hours. The numbers are small, and on 28 December the members also sat together, which made reviews faster. More in the [Kanban document](process/kanban.md).

### What was different from the plan

- **Time:** The project ran for about two weeks, from 16 December to 1 January, instead of six. We therefore kept the product small and did not write a separate report for week 3.
- **Board:** It was opened eight days after the start. Earlier work was added with its real dates.
- **Rules:** Pull request 6 was merged without a review, and at least ten cards skipped a column.
- **Web page:** It was planned, but its requirements were written only on 28 December (CR-06).
- **Balance:** Most commits come from one member. Each of the other members developed one rule with its tests and reviewed pull requests. See [contributions](process/contributions.md).

## 5. Changes of the requirements

The first baseline was made on 17 December. Eight change requests followed. Five of them changed a rule that already worked:

| Change | Before | After |
| --- | --- | --- |
| CR-02 | A late ticket was only shown as overdue | HIGH tickets after 4 hours and MEDIUM tickets after 48 hours are also escalated |
| CR-03 | The priority of a closed ticket could be changed | It is locked |
| CR-04 | Every user could create tickets | Only requesters can |
| CR-07 | The technician of a ticket never changed | A supervisor can give the ticket to another technician and must write a reason |
| CR-08 | The requester could read this reason, for example "Tarik is ill" | Only technicians and supervisors see it |

For each change, the failing test, the passing test and the regression result are in the [change log](requirements/change-log.md#changed-rules-and-their-tests).

## 6. Test results

| Check | Result |
| --- | --- |
| Automated tests | 196 of 196 pass on H2 and on PostgreSQL |
| Line coverage | 99.4 % of the domain layer (goal 80 %), 98.7 % of all Java code. The JavaScript of the page is not measured |
| TDD | [26 cycles](tdd/README.md) with failing and passing output |
| Acceptance tests | The three scenarios SC-01 to SC-03 pass |
| Browser test | Seven tests use the page in Chrome like a user, in every CI run. Five faults in a copy of the page were all found ([browser test](testing/browser-test.md)) |
| Fault injection | The limit was changed from 5 to 6 on purpose. The tests found it, and the exercise showed a second copy of the limit in the page (D-07) |
| NFR-01, speed | Passed: 95th percentile between 49 and 92 ms in four runs, limit 500 ms |
| NFR-02, usability | **Open** |
| NFR-03, health | Passed: checked in every CI run, limit 60 seconds |
| NFR-04, privacy | Passed: only password hashes, name, email and role are stored |

## 7. Defects and what they changed

Eight defects were found and fixed. Each one has a cause, a fix and a test or a recorded check in the [defect log](defects/defect-log.md). Three of them show best what we learned:

| Defect | Cause | What we changed |
| --- | --- | --- |
| D-02, concurrency: a technician got 6 tickets instead of 5 | Two requests counted the open tickets at the same time | The technician is locked while counting; tests with parallel requests |
| D-03, configuration: CI accepted files with conflict markers | The pipeline did not look at documents | CI rejects such files |
| D-07, logic: the page had its own copy of two limits | The numbers were written twice | The page asks the server for the limits |

## 8. CI, release and operation

Every pull request is built and tested on both databases. Only then the image is built, started and checked. The CI failure in our report is a **controlled exercise** and is labeled as such: a wrong rule stopped the pipeline before the image was built ([analysis](process/ci-failure-analysis.md)).

A tag on `main` runs all checks again and then publishes the image, the JAR file and the checksums. An update and a rollback use the same script. It makes a backup first and checks that no ticket is lost. CI also tries a version that does not start.

- Release `v0.9.0`: [published](https://github.com/berzang/team13-helpdesk/releases/tag/v0.9.0) on 2026-12-30 after all checks passed ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52635394927))
- Release `v1.0.0`: [published](https://github.com/berzang/team13-helpdesk/releases/tag/v1.0.0) on 2026-12-31 from commit `98ba80a` after all checks passed ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52948599465))
- Release `v1.0.1`: [published](https://github.com/berzang/team13-helpdesk/releases/tag/v1.0.1) on 2026-12-31 from commit `1fff13e` ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52969683773)). It meets the first condition of the client and is the version for the assessment
- Rollback: passed twice on 2026-12-31, `v1.0.0` to `v0.9.0` ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52949516129)) and `v1.0.1` to `v1.0.0` ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52970486166)). Each change took 6 to 12 seconds, and no ticket was lost. The database tables are the same in all releases, so a rollback with changed tables was not tried
- Independent setup: passed on 2026-12-30 on a Windows computer that never had Docker. Abdulatif Favaz, who did not write the setup, was responsible; an AI assistant ran the commands. The system was healthy 166 seconds after the start. Four gaps in the guides were found and corrected ([setup attempt](testing/setup-attempt.md))

## 9. Client acceptance

On 2026-12-31 the client accepted the product **with two conditions** ([session 03](requirements/elicitation/interview-03.md)). In this session the team gave no recommendations.

| Condition or remark | Result |
| --- | --- |
| Condition 1: a requester must not see why a ticket was given to another technician | Done test-first on the same day (CR-08), released in `v1.0.1` |
| Condition 2: a usability test with 5 people | **Open** |
| The page said that a technician is working before the work had started | Corrected in `v1.0.1` (defect D-08) |
| Urgent and overdue tickets should be on top, and the student should get a message when a ticket is solved | Next version. We added no new functions on the last day |

The client confirmed the names, the visibility and the rule that the first assignment counts as the response.

## 10. Known limitations

| Limitation | Effect |
| --- | --- |
| No email notifications | Users have to open the page to see a change. The client wants a message in the next version |
| The newest ticket is on top of the list | In busy weeks the supervisor has to use the dashboard to find escalated tickets. This is the first wish of the client for the next version |
| The browser test covers the main workflow in Chrome only | An error in another browser, on a phone or in the layout can stay unnoticed |
| Sessions are kept in memory | Users have to log in again after a restart |
| No HTTPS in the test environment | The system may only be used on the same computer. A real installation needs HTTPS |
| The dashboard loads all tickets | It is fast with 1,000 tickets and was not tested with more |
| Speed was measured on one laptop | A network would add time |
| Tickets that were answered late are not shown afterwards | The supervisor cannot check late answers. The client does not need this now |
| A ticket that is assigned but not started is never escalated | The supervisor has to look for it in the list. Found in the [independent review](requirements/independent-review.md) |
| A ticket cannot be cancelled, is never closed automatically and has no last day for a reopen. A supervisor can close it before the requester answers | Such cases have to be solved by talking to each other, also found in the review |
| The client is simulated | A real IT unit could have other wishes |

## 11. What we learned

- **Agree on limits and test them at the same time.** Our tests for the limit of 5 passed, but 20 parallel requests broke it. Assigning and reassigning a ticket now also have tests with parallel requests.
- **Write a rule only once.** The page had its own copy of two limits. The exercise with a wrong limit showed this, and now the page asks the server.
- **A green pipeline only proves what it checks.** Conflict markers in documents were not found until we added a check.
- **Try the emergency before it happens.** Our first rollback script stopped when the running version was broken, which is exactly the case it is made for. The trial showed this before the release.
- **A named reviewer is not enough.** Work moved faster when we asked who had time now.

## 12. Contributions

| Member | Own rule or main part | Also |
| --- | --- | --- |
| Berzan Geçit | Ticket workflow, API, web page, CI, release | Interviewer in sessions 01 and 03, browser test, reviews |
| Moaaz Alhamoud | Status history (SR-13) | Client role, risk register, demo plan, reviews |
| Abdulatif Favaz | Response deadline (SR-14, SR-15) | Coverage in CI, missing tests, independent setup, reviews |
| Ali Berkay Eren | Visibility of tickets (SR-18) | Interviewer in session 02, acceptance tests, reviews |
| Mert Erten | Dashboard numbers (SR-16) | Fault injection that found D-07, reviews |

Pull requests and reviews of each member are in [contributions](process/contributions.md).

## 13. Use of AI

We used Claude to draft code, tests and documents. The members decided about the requirements and reviewed the pull requests. Purpose, result and check of each use are in the [AI usage log](process/ai-usage-log.md).

## 14. Short user guide

The product starts with four commands, see [quick start](../README.md#quick-start-with-docker). The [first steps](../README.md#first-steps) show the way of one ticket with the demo users: report, assign, resolve, confirm.
