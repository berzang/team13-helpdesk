# Final Report – IT Help Desk

| | |
| --- | --- |
| University | Manisa Celal Bayar University, Department of Computer Engineering |
| Course | Software Engineering, Semester Project 2026 Fall |
| Team | 13: Berzan Geçit, Moaaz Alhamoud, Abdulatif Favaz, Ali Berkay Eren, Mert Erten |
| Topic | 4, IT Help Desk and Service Request Workflow |
| Method | Kanban |
| Assessed version | [`v1.0.1`](https://github.com/berzang/team13-helpdesk/releases/tag/v1.0.1), commit `1fff13e` |
| Status | Final version of 2026-12-31 |
| Evidence | [Evidence index](evidence-index.md) |

## Abstract

This report describes the development of a small IT help desk system for a university. Requesters report problems as tickets, a supervisor sets the priority and assigns each ticket, technicians solve it, and the requester confirms the solution or opens the ticket again. Five students worked on the project for about two weeks with Kanban. The business rules were developed test-first in 26 documented cycles. All 196 automated tests pass on two databases, and the line coverage of the domain layer is 99.4 %. Every change is checked by a pipeline that builds, tests and starts the product before it can be released. The simulated client accepted the product with two conditions. Both were met on the same day: a correction in version 1.0.1 and a usability test, in which four of five participants reached the goal. The report also explains what did not go well: an unequal number of commits, slow reviews at the beginning and one pull request without a review.

## 1. Introduction

### 1.1 Problem and client

At a university, problems with computers, networks and projectors are reported by email, by phone or in person. Nobody sees which problems are still open, who works on them and how long people have waited. Urgent problems are not handled first, because everybody says that their problem is urgent. Some problems are closed although they are not solved.

Our client is the head of the IT support unit of a faculty with about 2,000 students and 200 staff members. The unit has one supervisor and three to five technicians. **The client is simulated.** Moaaz Alhamoud, a member of the team, played this role in three sessions and in the review of pull request 18. The [role card](requirements/elicitation/simulated-client-profile.md) describes the goals and the limits of the role.

### 1.2 Product and scope

The product is a web application with a REST API and a database. Table 1 shows its six core capabilities.

**Table 1.** Core capabilities

| No. | Capability | Most important rule |
| --- | --- | --- |
| 1 | Requesters report a problem and follow their own tickets | A requester cannot see the tickets of others |
| 2 | A supervisor sets the priority and assigns a technician | A technician has at most 5 open tickets |
| 3 | Technicians start and solve a ticket | A solution note is required |
| 4 | The requester confirms the solution or opens the ticket again | At most twice |
| 5 | Every status change is stored | With person, time and note |
| 6 | The dashboard shows open, unassigned, overdue and escalated tickets | Deadlines depend on the priority |

**Not included** are email notifications, file attachments, university login, reports as files, and a list of tickets that were answered late. The client agreed to leave out the last one. The complete scope is in the [software requirements specification](requirements/srs.md) (SRS).

## 2. Requirements

### 2.1 Stakeholders

Table 2 shows who is interested in the system and who may decide what.

**Table 2.** Stakeholders and their interests

| Stakeholder | Interest | Decision authority |
| --- | --- | --- |
| Head of the IT support unit (client) | Overview, fair workload, measurable response times | Approves scope, priorities and changes |
| Supervisor | Give out work quickly, see late tickets | Sets the priority and assigns tickets |
| Technician | Clear list of the own work | Starts and solves the own tickets |
| Requester (student or staff) | Report quickly, see the progress | Confirms the solution or opens the ticket again |
| Faculty management | Simple numbers about the work | None, does not use the system |

Two interests are in conflict. Requesters want every ticket to be urgent, but technicians need a realistic workload. The client decided that only the supervisor sets the priority and that a technician has at most 5 open tickets.

### 2.2 Elicitation

We used two techniques: a document analysis and interviews. Table 3 also lists the activities that validated the result.

**Table 3.** Elicitation and validation activities

| Date | Activity | Main result |
| --- | --- | --- |
| 16 December | [Document analysis](requirements/elicitation/document-analysis-01.md) of help desks of other universities | Typical priorities, response times and statuses |
| 16 December | [Session 01](requirements/elicitation/interview-01.md) with the client | Status workflow, limit of 5 tickets, response times of 4, 24 and 72 hours |
| 28 December | [Session 02](requirements/elicitation/interview-02.md) with the client | Escalation of late tickets, handover to another technician |
| 31 December | [Session 03](requirements/elicitation/interview-03.md) after the client had used the product | Acceptance with two conditions |
| 31 December | [Independent review](requirements/independent-review.md) by a person outside the team | Five cases that no requirement covers |

In the first two sessions the team offered recommendations and the client accepted most of them. This is a weakness, because it is easier to agree than to think of something different. In session 03 we therefore gave no recommendations. The client then named three problems of the page and accepted the product only with conditions.

### 2.3 Specification

The [requirements register](requirements/requirements.md) contains 7 user requirements, 23 system requirements and 4 non-functional requirements. Each one has a source, a reason, a priority, a status and a way of verification. Rules with several conditions are also described in two form-based specifications and one decision table in the SRS. The non-functional requirements are in Table 4. Each of them has a limit that can be measured.

**Table 4.** Non-functional requirements

| ID | Requirement | Measure and limit |
| --- | --- | --- |
| NFR-01 | The ticket list responds quickly under peak load | 95 % of the requests below 500 ms with 1,000 tickets and 50 users |
| NFR-02 | A new requester can report a problem without help | At least 4 of 5 participants within 2 minutes at the first attempt |
| NFR-03 | The system reports its health | `UP` within 60 seconds after the start |
| NFR-04 | Only necessary personal data is stored | No readable password; only name, email and role |

Figure 1 shows what each role can do with the system. Requesters report problems, confirm solutions and open tickets again. Only a supervisor sets priorities, assigns tickets and sees the dashboard. Technicians start and solve the tickets that are assigned to them. Every use case needs a login.

![Use case diagram](design/diagrams/use-case.svg)

**Figure 1.** Use case diagram

**An unclear word.** "Respond" could mean the first contact, the assignment or the solution. In session 01 the client accepted that it means the assignment. All deadlines use this definition, and in session 03 the client confirmed it again for a ticket that is given to another technician.

### 2.4 Changes

The first baseline was made on 17 December. Eight change requests followed. Five of them changed a rule that already worked, see Table 5.

**Table 5.** Changes of rules that were already implemented

| Change | Before | After |
| --- | --- | --- |
| CR-02 | A late ticket was only shown as overdue | HIGH tickets after 4 hours and MEDIUM tickets after 48 hours are also escalated |
| CR-03 | The priority of a closed ticket could be changed | It is locked |
| CR-04 | Every user could create tickets | Only requesters can |
| CR-07 | The technician of a ticket never changed | A supervisor can give the ticket to another technician and must write a reason |
| CR-08 | The requester could read this reason, for example "Tarik is ill" | Only technicians and supervisors see it |

For each of these changes, the [change log](requirements/change-log.md#changed-rules-and-their-tests) shows the old rule, the new rule, the failing test, the passing test and the regression result. The [evidence index](evidence-index.md#one-requirement-from-its-source-to-the-release) follows one requirement (SR-23) from the interview to the release.

## 3. Design

### 3.1 Architecture

The system is one Spring Boot application with a REST API and a web page (Figure 2). The page and the tests use the same API. All rules about tickets are in the domain layer, which does not know the web or Spring. Only the check who may open the dashboard and the list of technicians is in the service layer. The layers and their interfaces are described in the [architecture document](design/architecture.md).

![Architecture overview](design/diagrams/architecture.png)

**Figure 2.** Architecture overview

### 3.2 Life of a ticket

The ticket is the central object. Figure 3 shows its five states. Every arrow is a rule with tests, and every other change is rejected. A solved ticket that is opened again returns to the same technician, because this person already knows the problem.

![State diagram of a ticket](design/diagrams/state.png)

**Figure 3.** State diagram of a ticket

### 3.3 Important decisions

Every decision in Table 6 also has a disadvantage, which we accepted knowingly.

**Table 6.** Important design decisions

| Decision | Reason | Price |
| --- | --- | --- |
| The rules are inside the class `Ticket` | One place for each rule, fast tests without a server | The class grows with every rule |
| The technician is locked while an assignment is checked | 20 parallel requests accepted 6 tickets instead of 5 (defect D-02) | Assignments to the same technician wait for each other |
| The login starts a session | Checking the password in every request was too slow: 2,286 ms instead of the allowed 500 ms | Sessions are lost after a restart |
| All tests run on H2 and on PostgreSQL | Differences between the databases are found early | The pipeline takes longer |
| A hidden ticket gives "not found" and not "forbidden" | "Forbidden" would tell a requester that the ticket exists | The user cannot see whether the number is wrong |
| Web page without a framework | No second build, no additional libraries | More own code. The browser test covers the main workflow in Chrome only |

All nine decisions with their alternatives are in the [architecture document](design/architecture.md#3-decisions-and-trade-offs). Two of them, the lock and the session, were changed after a test or a measurement had shown a problem.

### 3.4 Classes and interactions

Figure 4 shows the classes of the domain. `Ticket` contains the rules. It gets the current time and the number of open tickets from outside, so the limits can be tested without waiting and without a database. The history belongs to the ticket: one private method changes the status and writes the entry, so no change can be forgotten. The domain knows only the number and the role of a person (`Actor`), never the email or the password.

Figure 5 shows how a ticket is assigned. The role is checked first, so other users cannot find out which technicians exist. Then the technician is locked and the open tickets are counted. The lower part shows the failure path: with 5 open tickets the request is rejected and nothing is changed.

Figure 6 shows how a problem is reported. It contains four ways in which the request can fail: no login, an unreadable request, a user who is not a requester, and a missing or too long field. In none of these cases a ticket is stored.

How the models changed during the project is listed in the [UML document](design/uml.md#model-history).

![Class diagram of the domain](design/diagrams/class.png)

**Figure 4.** Class diagram of the domain

![Sequence diagram: assign a ticket](design/diagrams/sequence-assign.png)

**Figure 5.** Sequence diagram: assign a ticket

![Sequence diagram: report a problem](design/diagrams/sequence-report.png)

**Figure 6.** Sequence diagram: report a problem

## 4. Process

### 4.1 Kanban

We chose Kanban because the five members had time at different hours and the work arrived in small pieces of different size. Sprints with fixed dates did not fit into about two weeks. One card is one result that can be reviewed and merged alone.

The board has the columns To Do, Ready, In Progress, In Review and Done. At most 3 cards may be in progress and 2 in review. A card is done only when its acceptance criteria are met, the tests pass, another member approved the pull request, CI is green and the documents are updated. The rules are in the [Kanban document](process/kanban.md).

### 4.2 Measurements

The cycle time begins with the first commit of a pull request and ends with its merge. The review wait ends with the first review by another member. The numbers in Table 7 come from Git and GitHub. They cover the 28 pull requests up to number 30 that were merged from 22 to 31 December, which is a throughput of about three per day.

**Table 7.** Flow measurements

| Measure | PR 1–7 (22–27 Dec.) | PR 8–21 (27–29 Dec.) | PR 23–30 (30–31 Dec.) | All |
| --- | --- | --- | --- | --- |
| Cycle time, median | 12.6 h | 1.4 h | 0.8 h | 1.4 h |
| Cycle time, maximum | 47.8 h | 86.9 h | 25.8 h | 86.9 h |
| Review wait, median | 8.2 h | 1.1 h | 0.4 h | 1.0 h |
| Review wait, maximum | 24.9 h | 17.7 h | 11.8 h | 24.9 h |

The longest cycle time, 86.9 hours, belongs to the UML models. They were started early and then waited while the code changed. This was also the oldest unfinished item.

### 4.3 Bottleneck and improvements

The bottleneck was the review and not the development. Pull requests 1 and 7 were ready after a few minutes, but the first review came after 22.8 and 24.9 hours. Each card named a fixed reviewer, who often had no time at that moment. Table 8 shows the two improvements that we can support with numbers.

**Table 8.** Two process improvements with their effect

| Improvement | Before (PR 1–7) | After (PR 8–21) | Later (PR 23–30) |
| --- | --- | --- | --- |
| Ask the member who has time now, not the one on the card | Median wait 8.2 hours | Median wait 1.1 hours | Median wait 0.4 hours |
| CI rejects files with conflict markers | 1 of 7 pull requests had markers | 0 of 14 | 0 of 7 |

The numbers are small. On 28 December the members also sat together, which made reviews faster, so the improvement is not the only reason for the better values.

### 4.4 Code review

Every change goes through a pull request and needs the approval of another member. This rule was broken once, see [section 4.6](#46-what-was-different-from-the-plan). In 7 of the 28 merged pull requests up to number 30 the reviewer first asked for changes. Table 9 gives four examples in which this changed the product or the tests.

**Table 9.** Reviews with an effect on the product

| Pull request | Reviewer | Effect |
| --- | --- | --- |
| [3](https://github.com/berzang/team13-helpdesk/pull/3) | Ali Berkay Eren | The database test also checks the previous status and the time |
| [7](https://github.com/berzang/team13-helpdesk/pull/7) | Abdulatif Favaz | Actions on the ticket of another requester answer "not found" |
| [17](https://github.com/berzang/team13-helpdesk/pull/17) | Abdulatif Favaz | The page shows the technician and keeps typed text (defect D-06) |
| [18](https://github.com/berzang/team13-helpdesk/pull/18) | Moaaz Alhamoud as the client | Filter by technician and a required reason for a handover |

### 4.5 Risks

The [risk register](process/risk-register.md) was written on 29 December with eight risks. This was late, because the first list of risks was only in our internal proposal. On 31 December four risks were closed, four stayed open until the delivery. Table 10 shows the four risks that influenced the last days.

**Table 10.** Important risks and what we did

| Risk | What we did |
| --- | --- |
| R-07: the instructor cannot open the private repository | Closed: the repository is public since 31 December |
| R-02: a late change breaks something that works | From 31 December only corrections, each with a failing test first and the complete pipeline |
| R-03: a release or a rollback fails, because it was never tried | Closed: three releases and two rollbacks with published versions, see [section 6.3](#63-releases-and-rollback) |
| R-01: the usability test is not finished in time | Closed: carried out in the evening of 31 December |

### 4.6 What was different from the plan

- **Time.** The project ran for about two weeks, from 16 December to 1 January, instead of six. We therefore kept the product small and did not write a separate report for week 3.
- **Board.** It was opened eight days after the start. Earlier work was added with its real dates.
- **Rules.** Pull request 6 was merged after three minutes without a review, which broke our own rule. At least ten cards skipped a column, and twice there were three cards in review instead of two.
- **Web page.** It was planned, but its requirements were written only on 28 December (CR-06).
- **Balance.** Most commits come from one member. Each of the other members developed one rule with its tests and reviewed pull requests, see [section 11](#11-contributions).
- **Rehearsal.** The five members did not find a common time to rehearse the demonstration before the delivery. The [demo plan](process/demo-and-defense.md) and all technical steps are prepared.

## 5. Test-driven development and testing

### 5.1 Test-driven development

The rules of the domain were developed in small cycles: first a failing test, then the code, then an improvement of the structure where it was useful. The [TDD index](tdd/README.md) documents 26 cycles with the output of the failing and the passing run. Every member has at least one cycle. In the cycles 12 to 15 the tests also failed first, but the failing and the passing version were committed together afterwards. For these four cycles the order is only visible in the saved outputs. Table 11 shows a cycle that began with a review.

**Table 11.** Example of a cycle: a hidden ticket must not be revealed (cycle 11, SR-18)

| Step | Evidence |
| --- | --- |
| Reason | In the review of [pull request 7](https://github.com/berzang/team13-helpdesk/pull/7) Abdulatif Favaz found that some actions showed another requester that a hidden ticket exists |
| Red | [6 tests fail](tdd/SR-18-api-actions-red.txt): the answer is 403 or 409 instead of 404. The behavior was missing, the code compiled |
| Green | [97 of 97 tests pass](tdd/SR-18-api-actions-green.txt): every action loads the ticket through the same visibility check |
| Refactor | The unchecked method was removed, so no new action can forget the check |

### 5.2 Tests by level

Most tests check the domain, because the rules are there and these tests need only milliseconds. Table 12 shows all levels.

**Table 12.** Automated tests of version 1.0.1

| Level | Tests | What they check |
| --- | --- | --- |
| Domain | 104 | Rules, limits, permissions and transitions without a server |
| Integration | 82 | REST API, database, login and parallel requests |
| Acceptance | 3 | The scenarios SC-01 to SC-03 of the SRS |
| Browser | 7 | The web page in Chrome, used like a real user |
| **Total** | **196** | All pass on H2 and on PostgreSQL |

Limits are tested on both sides: a title with 100 and with 101 characters, a technician with 4 and with 5 open tickets, and a deadline at the exact moment and one second later. Every action is also tested with a user who is not allowed to do it.

The line coverage is 99.4 % for the domain layer (goal 80 %) and 98.7 % for all Java code. The JavaScript of the web page is not measured. Coverage shows only which lines ran, not whether the results were checked. Therefore we also tested the tests.

### 5.3 Do the tests find faults?

In two exercises we changed the program on purpose and checked whether a test fails (Table 13).

**Table 13.** Faults that were made on purpose in a copy of the project

| Exercise | Fault | Result |
| --- | --- | --- |
| [Fault injection](testing/fault-injection.md) by Mert Erten | The limit of open tickets was changed from 5 to 6 | 6 of 187 tests failed, all six check this limit. The exercise also showed that the page had its own copy of the limit (defect D-07) |
| [Browser test](testing/browser-test.md) | Five faults in the web page | All five were found, each by another test |

### 5.4 Non-functional requirements

Table 14 shows the results for the limits of Table 4. All four are met.

**Table 14.** Results of the non-functional requirements

| ID | Result | Evidence |
| --- | --- | --- |
| NFR-01, speed | **Passed.** 95 % of the requests took at most 49 to 92 ms in four runs, limit 500 ms | [Performance test](testing/performance-test.md) |
| NFR-02, usability | **Passed.** 4 of 5 participants reported the problem within 2 minutes, at the first attempt and without help | [Usability test](testing/usability-test.md) |
| NFR-03, health | **Passed** in every CI run, limit 60 seconds | [Pipeline](../.github/workflows/ci.yml) |
| NFR-04, privacy | **Passed.** Only password hashes, name, email and role are stored | `StoredUserDataTest` |

The usability test was carried out on 31 December with five students who did not know the system. All five finished the task at the first attempt and without help. Three times were measured: 39, 28 and 26 seconds. For another participant the saved times prove less than 117 seconds. For the first participant the clock was started too late, so this person does not count as passed. The result is therefore exactly the required four of five. **The most useful result was not the time:** three participants had to think about which category a projector belongs to. Examples next to each category would help in the next version.

## 6. Continuous integration and delivery

### 6.1 Pipeline

Every pull request and every change of `main` starts the [pipeline](../.github/workflows/ci.yml) in GitHub Actions. It has three jobs. The first one rejects conflict markers, builds the product and runs all tests on H2. The second one runs all tests on PostgreSQL. Only when both are green, the third one builds the container image, starts the system and checks it with a smoke test. The same job also updates the running system, starts a broken version on purpose and goes back.

### 6.2 A failed run

From the beginning to the release `v1.0.1` and its rollback trial, the workflows ran 87 times, and only one run failed. This failure was not real. Because we had no real failure to analyze, we made a **controlled exercise**: one comparison in the deadline rule was changed on a separate branch. The code still compiled, but three tests failed on both databases, and no image was built. The first failed test named the problem directly. The faulty and the corrected run are linked in the [analysis](process/ci-failure-analysis.md).

### 6.3 Releases and rollback

A tag on `main` runs all checks again and then publishes the image, the JAR file and the checksums. An update and a rollback use the same script. It makes a backup first and checks that no ticket is lost. Table 15 lists the published versions.

**Table 15.** Releases

| Version | Date | Content |
| --- | --- | --- |
| [`v0.9.0`](https://github.com/berzang/team13-helpdesk/releases/tag/v0.9.0) | 30 December | Release candidate ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52635394927)) |
| [`v1.0.0`](https://github.com/berzang/team13-helpdesk/releases/tag/v1.0.0) | 31 December | First complete version ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52948599465)) |
| [`v1.0.1`](https://github.com/berzang/team13-helpdesk/releases/tag/v1.0.1) | 31 December | First condition of the client, **version for the assessment** ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52969683773)) |

The rollback was tried twice with published versions: from `v1.0.0` to `v0.9.0` ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52949516129)) and from `v1.0.1` to `v1.0.0` ([run](https://github.com/berzang/team13-helpdesk/actions/runs/52970486166)). Each change took 6 to 12 seconds, and no ticket was lost. The database tables are the same in all releases, so a rollback with changed tables was not tried. More details are in [release and rollback](process/release.md).

### 6.4 Independent setup

On 30 December the system was installed on a Windows computer that never had Docker. Abdulatif Favaz, who did not write the setup, was responsible. An AI assistant ran the commands on his computer. The system was healthy 166 seconds after the start. The attempt found four gaps in the guides, which were corrected. The most important one: after a restart, an installed release went back to another version. The [record](testing/setup-attempt.md) contains all steps.

## 7. Defects

Eight defects were found and fixed. Each one has a cause, a fix and a test or a recorded check in the [defect log](defects/defect-log.md). Table 16 shows the four that changed most.

**Table 16.** Selected defects

| Defect | Class | Cause | What we changed |
| --- | --- | --- | --- |
| D-02: a technician got 6 tickets instead of 5 | Concurrency | Two requests counted the open tickets at the same time | The technician is locked while counting; tests with parallel requests |
| D-03: CI accepted files with conflict markers | Configuration | The pipeline did not look at documents | CI rejects such files |
| D-07: the page had its own copy of two limits | Logic | The numbers were written twice | The page asks the server for the limits |
| D-08: the page said that a technician is working before the work had started | Logic | Only two cases were distinguished | Every status has its own text, checked in the browser test |

Three other defects had the same reason: the tests used only valid input or an existing technician. The lesson is to test every new request also with a missing field, a wrong type, an unknown value and a user without permission.

## 8. Acceptance and review

### 8.1 Client acceptance

On 31 December the client accepted the product **with two conditions** ([session 03](requirements/elicitation/interview-03.md)). Table 17 shows what happened with each point.

**Table 17.** Conditions and remarks of the client

| Condition or remark | Result |
| --- | --- |
| Condition 1: a requester must not see why a ticket was given to another technician | Done test-first on the same day (CR-08), released in `v1.0.1` |
| Condition 2: a usability test with 5 people | Done on the same day, 4 of 5 participants passed ([section 5.4](#54-non-functional-requirements)) |
| The page said that a technician is working before the work had started | Corrected in `v1.0.1` (defect D-08) |
| Urgent and overdue tickets should be on top, and the requester should get a message when a ticket is solved | Next version. We added no new functions on the last day |

The client confirmed the names on the page, the visibility of the tickets and the rule that the first assignment counts as the response.

### 8.2 Independent review

A person outside the team and the course read a short summary of five rules and answered four questions. The person is neither the instructor nor a member of another project team, which would have been better. The client role-player reviewed the requirements too, in pull request 18 and in session 03, but this person is also a member of our team. The outside reviewer found no contradiction. Ten questions were already answered in our register, but five cases are really open, for example a ticket that is assigned but never started. They are listed in [section 9](#9-limitations). Two terms in the glossary were explained better after the [review](requirements/independent-review.md).

## 9. Limitations

Table 18 names what the product cannot do and what this means in practice.

**Table 18.** Known limitations and their effect

| Limitation | Effect |
| --- | --- |
| The client is simulated by a member of the team | A real IT unit could have other wishes |
| The page does not explain the categories | New users have to think about where a device belongs. Found in the usability test |
| No email notifications | Users have to open the page to see a change. The client wants a message in the next version |
| The newest ticket is on top of the list | In busy weeks the supervisor has to use the dashboard to find escalated tickets. This is the first wish of the client for the next version |
| A ticket that is assigned but not started is never escalated | The supervisor has to look for it in the list |
| A ticket cannot be cancelled, is never closed automatically and has no last day for opening it again. A supervisor can close it before the requester answers | Such cases have to be solved by talking to each other |
| Tickets that were answered late are not shown afterwards | The supervisor cannot check late answers. The client does not need this now |
| The browser test covers the main workflow in Chrome only | An error in another browser, on a phone or in the layout can stay unnoticed |
| Sessions are kept in memory | Users have to log in again after a restart |
| No HTTPS in the test environment | The system may only be used on the same computer. A real installation needs HTTPS |
| The dashboard loads all tickets, and the speed was measured on one laptop | It is fast with 1,000 tickets and was not tested with more or over a network |

## 10. What we learned

- **Agree on limits and test them at the same time.** Our tests for the limit of 5 passed, but 20 parallel requests broke it. Assigning and reassigning a ticket now also have tests with parallel requests.
- **Write a rule only once.** The page had its own copy of two limits. The exercise with a wrong limit showed this, and now the page asks the server.
- **A green pipeline only proves what it checks.** Conflict markers in documents were not found until we added a check.
- **Try the emergency before it happens.** Our first rollback script stopped when the running version was broken, which is exactly the case it is made for. The trial showed this before the release.
- **A named reviewer is not enough.** Work moved faster when we asked who had time now.
- **Let the client use the product early.** The client found two problems that 193 green tests did not show. With an earlier trial we would have had more time for the other wishes.

## 11. Contributions

Every member took part in a client session, developed a rule with its tests and reviewed pull requests of others. Table 19 names the main parts and pull requests that can be checked.

**Table 19.** Contributions of the members

| Member | Own rule or main part | Also | Pull requests |
| --- | --- | --- | --- |
| Berzan Geçit | Ticket workflow, API, web page, CI, release | Interviewer in sessions 01 and 03, browser test, usability test, reviews | [1](https://github.com/berzang/team13-helpdesk/pull/1), [2](https://github.com/berzang/team13-helpdesk/pull/2), [17](https://github.com/berzang/team13-helpdesk/pull/17), [26](https://github.com/berzang/team13-helpdesk/pull/26), [30](https://github.com/berzang/team13-helpdesk/pull/30) and others |
| Moaaz Alhamoud | Status history (SR-13) | Client role, risk register, demo plan, reviews | [3](https://github.com/berzang/team13-helpdesk/pull/3), [20](https://github.com/berzang/team13-helpdesk/pull/20), [28](https://github.com/berzang/team13-helpdesk/pull/28) |
| Abdulatif Favaz | Response deadline (SR-14, SR-15) | Coverage in CI, missing tests, independent setup, reviews | [5](https://github.com/berzang/team13-helpdesk/pull/5), [8](https://github.com/berzang/team13-helpdesk/pull/8), [12](https://github.com/berzang/team13-helpdesk/pull/12), [27](https://github.com/berzang/team13-helpdesk/pull/27) |
| Ali Berkay Eren | Visibility of tickets (SR-18) | Interviewer in session 02, acceptance tests, reviews | [4](https://github.com/berzang/team13-helpdesk/pull/4), [19](https://github.com/berzang/team13-helpdesk/pull/19) |
| Mert Erten | Dashboard numbers (SR-16) | Fault injection that found D-07, reviews | [6](https://github.com/berzang/team13-helpdesk/pull/6), [21](https://github.com/berzang/team13-helpdesk/pull/21) |

The number of commits is not equal: up to pull request 30, 99 of 119 commits on `main` come from Berzan Geçit (without merge commits). The pull requests and reviews of each member, and the reviews that changed the product, are listed in [contributions](process/contributions.md).

## 12. Use of AI

We used Claude, an AI assistant, to draft code, tests and documents, to check the running application and to translate records into English. Six of the eight defects were first found with it. The answers in the client sessions come from the role-player, and the members decided about the reviews of the pull requests. We are responsible for the result. Purpose, result and check of each use are in the [AI usage log](process/ai-usage-log.md).

## 13. Short user guide

The product needs Git and Docker. These four commands start it, more help is in the [quick start](../README.md#quick-start-with-docker):

```bash
git clone https://github.com/berzang/team13-helpdesk.git
cd team13-helpdesk
cp .env.example .env
docker compose up --detach --build
```

Open `http://localhost:8080`. The password of all demo users is `demo1234`. Table 20 shows the way of one ticket.

**Table 20.** The way of one ticket

| Step | User | Action |
| --- | --- | --- |
| 1 | `student@helpdesk.test` | Fill in **Report a problem** and press **Send report** |
| 2 | `supervisor@helpdesk.test` | Open the ticket, save a priority and assign a technician |
| 3 | `tech1@helpdesk.test` | Press **Start work**, write the solution and press **Mark as resolved** |
| 4 | `student@helpdesk.test` | Confirm the solution or open the ticket again |

## References

1. Course guide: *Software Engineering Semester Project – Process Management, Requirements Engineering and DevOps*, 2026 Fall.
2. Team 13: *team13-helpdesk*, source code, pull requests, pipeline runs and releases. <https://github.com/berzang/team13-helpdesk>
3. Team 13: [Software Requirements Specification](requirements/srs.md) and [requirements register](requirements/requirements.md).
4. Libraries, tools and their licenses: [tools and dependencies](process/tools-and-dependencies.md).

The following pages were used in the [document analysis](requirements/elicitation/document-analysis-01.md) and opened on 16 December 2026:

5. Cornell University IT: [Priority](https://tdx.cornell.edu/TDClient/189/Portal/KB/ArticleDet?ID=7707).
6. InvGate: [ITIL Priority Matrix](https://blog.invgate.com/itil-priority-matrix).
7. ManageEngine: [Automated ticket routing and round robin ticket assignment](https://www.manageengine.com/products/service-desk/help-desk-load-balancing.html).
8. Ohio University: [TDX ticket automatic closure clarified](https://www.ohio.edu/oit/initiatives/completed/teamdynamix/automatic-ticket-closure).
9. University of Colorado Boulder: [I&R IT Service Response Times, explained](https://www.colorado.edu/fm/2025/04/21/ir-it-service-response-times-explained).
10. University of Washington: [Operational Metrics – Information Technology](https://it.uw.edu/?p=177668).
11. University of Wisconsin–Madison: [WiscIT – Reopening an Incident](https://kb.wisc.edu/wiscit/164383).
12. Western University of Health Sciences: [IT Service Level Agreements](https://support.westernu.edu/TDClient/1848/Portal/KB/Article/96951/IT-Service-Level-Agreements-SLAs).
13. Zendesk: [About the ticket lifecycle and ticket statuses](https://support.zendesk.com/hc/en-us/articles/8263915942938-About-the-ticket-lifecycle-and-ticket-statuses).
