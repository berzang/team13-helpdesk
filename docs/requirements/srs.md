# Software Requirements Specification – IT Help Desk

| | |
| --- | --- |
| Version | 0.13 |
| Date | 2026-12-31 |
| Team | Team 13: Berzan Geçit, Moaaz Alhamoud, Abdulatif Favaz, Mert Erten, Ali Berkay Eren |
| Status | Accepted by the client with conditions ([session 03](elicitation/interview-03.md)); requirements marked *Proposed* were not discussed with the client |
| Requirement source of truth | [requirements.md](requirements.md) v1.7 – this SRS refers to requirement IDs instead of copying them |

---

## 1. Introduction

### 1.1 Purpose
This document describes what the IT Help Desk system shall do and under which constraints. It is written for the client (Head of the IT Support Unit, simulated), the team and the instructor.

### 1.2 Scope
The system lets students and staff report IT problems as tickets, lets a supervisor prioritise and assign them, lets technicians resolve them, and gives the supervisor an overview of open, unassigned, overdue and escalated work.

**In scope:** ticket creation and classification, priority, assignment with a workload limit, status workflow with resolution note, reopen limit, closing, status history, response deadline, overdue detection and escalation, dashboard, role-based access, web interface.

**Deferred (out of scope for this release):** email notifications, file attachments, integration with a university login (SSO), showing late assignments afterwards (G-6), reporting exports.

### 1.3 Definitions and glossary

| Term | Meaning |
| --- | --- |
| Ticket | One reported IT problem and everything that happens to it |
| Requester | Student or staff member who reports a problem |
| Technician | IT staff member who works on assigned tickets |
| Supervisor | IT staff member who sets priorities and assigns tickets |
| Open ticket (per technician) | Ticket in status ASSIGNED or IN_PROGRESS for that technician (SR-06, SR-16) |
| Open ticket (dashboard) | Any ticket that is not CLOSED (SR-16) |
| Response | Assignment of the ticket to a technician (interview 01, F2) |
| Response deadline | Creation time + 4 / 24 / 72 calendar hours for HIGH / MEDIUM / LOW (SR-14) |
| Overdue | Still NEW after the response deadline (SR-15) |
| Escalated | Still NEW more than 4 hours (HIGH) or 48 hours (MEDIUM) after creation; LOW tickets are never escalated (SR-19) |
| Resolved | The technician has solved the problem and written a note. The requester can confirm it or reopen the ticket (SR-10, SR-11) |
| Closed | Final state after the confirmation of the requester or a supervisor. Nothing can be changed any more (SR-12) |
| Reopen | Requester sends a RESOLVED ticket back to the same technician (SR-11) |

### 1.4 References
Course guide (Software Engineering Semester Project 2026 Fall); Sommerville, *Software Engineering*, Chapter 4; [interview 01](elicitation/interview-01.md); [session 02](elicitation/interview-02.md); [document analysis 01](elicitation/document-analysis-01.md).

---

## 2. Overall description

### 2.1 Client and stakeholders

The client is **simulated** ([role card](elicitation/simulated-client-profile.md)): the IT Support Unit of a fictional faculty with about 2,000 students, 200 staff, one supervisor and three to five technicians. Requests arrive today by email, phone and walk-in and get lost.

| Stakeholder | Interest | Decision authority | Represented by and contact |
| --- | --- | --- | --- |
| Head of IT Support Unit (client) | Overview, fair workload, measurable response times | Approves scope, priorities and changes of requirements | Moaaz Alhamoud (role-player): [session 01](elicitation/interview-01.md), [session 02](elicitation/interview-02.md) and the review of PR #18 |
| Supervisor (operates the system) | Dispatch work quickly, see overdue and escalated tickets | Sets the priority, assigns tickets, may close a resolved ticket | User role SUPERVISOR; needs only known through the client |
| Technician (operates the system) | Clear list of own work, document fixes | Starts and resolves the own tickets | User role TECHNICIAN; needs only known through the client |
| Requester (student, staff) | Report quickly, see progress, reopen if not fixed | Confirms the solution or reopens the ticket | User role REQUESTER; five students took part in the [usability test](../testing/usability-test.md) |
| Faculty management (affected, does not use the system) | Simple workload numbers | None in the system | Not contacted; the goal comes from the role card |
| Instructor | Independent review, assessment | Assesses the project | Course instructor |

**Conflicts.** Requesters want every ticket to be urgent, technicians need a realistic workload: only the supervisor sets the priority, and a technician has at most 5 open tickets. The supervisor wants to move work freely, a technician wants to keep a started ticket: the supervisor may move it, but must write a reason (CR-07).

### 2.2 Product perspective
A new stand-alone web application with a REST API; no existing system is replaced except email and phone handling. Architecture: [architecture.md](../design/architecture.md).

### 2.3 User classes
See the [use case diagram](../design/uml.md#1-use-case-diagram). Each user has exactly one role (SR-17).

### 2.4 Assumptions and dependencies

| ID | Assumption | Source | Effect if wrong |
| --- | --- | --- | --- |
| AS-01 | Any student or staff member with a Requester account may create tickets | OQ-02, **confirmed** in session 02 (Q2) | – |
| AS-02 | Title, description, category and location are required; contact details come from the account | OQ-03, **confirmed** in session 02 (Q3) | – |
| AS-03 | Deadlines use calendar hours, not working hours | Interview 01, F3 | SR-14 logic changes |
| AS-04 | Users are created by the IT unit; no self-registration in this release | Team | New use case "Register" |
| AS-05 | The system runs on one server with one database; at most 50 concurrent users | Interview 01, I1 | NFR-01 conditions change |
| AS-06 | A ticket without a priority is escalated like a MEDIUM ticket | Team, **confirmed** in session 02 (Q11) | – |
| AS-07 | A ticket that is given to another technician returns to ASSIGNED, the limit of 5 applies to the new technician, and the first assignment time stays | Team, **confirmed** by the client in the review of PR #18 and in session 03 (Q4) | – |

### 2.5 Feasibility

The first assessment was part of the internal project proposal of 2026-12-15. The last column was added on 2026-12-31.

| Topic | Assessment | What happened |
| --- | --- | --- |
| Technology | Java, Spring Boot and a relational database are free and well documented | Confirmed. No paid service was needed |
| Team | Different experience with Java, Spring Boot and Git was seen as a high risk | It happened: most code comes from one member. Each member developed at least one rule test-first ([contributions](../process/contributions.md)) |
| Data | Only synthetic users and tickets | Confirmed (ORG-03) |
| Infrastructure | One laptop with containers is enough, no cloud | Confirmed by the [performance test](../testing/performance-test.md) and the [independent setup](../testing/setup-attempt.md) |
| Time | The main constraint, so only the core workflow and three deferred features | About two weeks instead of six; the features stayed deferred |
| External systems | Email server and university login are outside the boundary | Not needed for the core workflow |

---

## 3. User requirements

UR-01 … UR-07 in [requirements.md – User requirements](requirements.md#user-requirements).

---

## 4. System requirements

| Group | Requirements |
| --- | --- |
| Ticket creation and classification | SR-01 … SR-04 |
| Assignment | SR-05 … SR-07 |
| Status workflow | SR-08 … SR-13, [transition table](requirements.md#status-transition-table) |
| Deadlines and dashboard | SR-14 … SR-16 |
| Users and access | SR-17, SR-18 |

Full statements, sources, priorities and verification methods: [requirements.md – System requirements](requirements.md#system-requirements). The rule-rich operations are specified below in form-based style.

### 4.1 Form-based specification: Create ticket

| Field | Content |
| --- | --- |
| Function | Create ticket |
| Requirements | SR-01, SR-02, SR-03, SR-17 |
| Description | A requester reports a new IT problem. Technicians and supervisors cannot create tickets (CR-04) |
| Inputs | `title`, `description`, `category`, `location` |
| Source | Requester through UI or `POST /api/tickets` |
| Outputs | The stored ticket with `id`, status NEW, creation time; HTTP 201 |
| Action | Trim text fields; check category, title, description and location in this order; on the first violation reject and report only that field; otherwise store the ticket with status NEW, no priority, no technician, reopen count 0 and the current time |
| Requires | Valid login (otherwise 401) with the role REQUESTER (otherwise 403) |
| Pre-condition | – |
| Post-condition | Exactly one new ticket in status NEW; on rejection no ticket is stored |
| Side effects | None. Creation is not a status change, so SR-13 stores no history entry for it |

| Input | Rule | Error (400 `detail`) |
| --- | --- | --- |
| title | 1–100 characters after trimming | `title is required` / `title must be at most 100 characters` |
| description | 1–2000 characters after trimming | `description is required` / `description must be at most 2000 characters` |
| category | One of HARDWARE, SOFTWARE, NETWORK, ACCOUNT | `category is required` / `category must be one of: HARDWARE, SOFTWARE, NETWORK, ACCOUNT` |
| location | 1–50 characters after trimming | `location is required` / `location must be at most 50 characters` |

Tested in `TicketTest`: a 100-character title is accepted; 101, 2001 and 51 characters are rejected; null, empty and blank values are rejected. Exactly 2000 (description) and 50 (location) characters are accepted.

### 4.2 Form-based specification: Assign ticket

| Field | Content |
| --- | --- |
| Function | Assign ticket |
| Requirements | SR-05, SR-06, SR-07 |
| Description | The supervisor gives a NEW ticket to a technician |
| Inputs | Ticket id (path), `technicianId` |
| Source | Supervisor through UI or `POST /api/tickets/{id}/assign` |
| Outputs | The ticket with status ASSIGNED, `technicianId` and `assignedAt`; HTTP 200 |
| Action | Load the ticket; load and lock the technician, so that a parallel assignment to the same technician waits; count the technician's tickets in ASSIGNED or IN_PROGRESS; apply the decision table in §4.3; on success set technician, assignment time and status ASSIGNED |
| Requires | Valid login; ticket exists and is visible to the user (otherwise 404); role SUPERVISOR (otherwise 403); `technicianId` is given and is a number (otherwise 400); the user exists (otherwise 404). The role is checked before the user is looked up, so other roles do not learn which users exist |
| Pre-condition | Ticket is NEW and has a priority |
| Post-condition | Success: ticket ASSIGNED, technician's open count + 1. Rejection: ticket unchanged |
| Side effects | Ticket no longer counts as unassigned, overdue or escalated on the dashboard |

### 4.3 Decision table: Assign ticket

Conditions are checked in this order; the first rule that matches decides.

| Rule | 1 | 2 | 3 | 4 | 5 | 6 |
| --- | --- | --- | --- | --- | --- | --- |
| Actor is a supervisor | N | Y | Y | Y | Y | Y |
| Ticket status is NEW | – | N | Y | Y | Y | Y |
| Priority is set | – | – | N | Y | Y | Y |
| Target user is a technician | – | – | – | N | Y | Y |
| Technician has fewer than 5 open tickets | – | – | – | – | N | Y |
| **Outcome** | 403 Not allowed | 409 `cannot assign a ticket in status …` | 409 `priority must be set before assignment` | 409 `tickets can only be assigned to technicians` | 409 `technician already has 5 open tickets` | **200, status ASSIGNED** |

(– = not relevant.) Each column has at least one test in `TicketAssignmentTest`; columns 5 and 6 also in `TicketApiIntegrationTest`.

---

## 5. External interfaces

### 5.1 REST API

The web page and `/actuator/health` and `/actuator/info` are public; all other addresses require a login. The first request uses HTTP Basic and starts a session of 30 minutes; later requests can send the session cookie instead of the password. Request and response bodies are JSON. Errors use `application/problem+json` with `title`, `status` and `detail`, except 401, which has no body.

Error codes: 400 invalid input (`detail` names the wrong field) · 401 no valid login · 403 role or person not allowed · 404 ticket or user not found, or ticket not visible · 409 rule violated or ticket changed by someone else at the same time.

| Method and path | Role | Body | Success | Requirements |
| --- | --- | --- | --- | --- |
| `POST /api/tickets` | Requester | `{title, description, category, location}` | 201 ticket / 403 for other roles | UR-01, SR-01 … SR-03 |
| `GET /api/tickets?page=0&size=20` | Any; a requester gets only own tickets | – | 200 list, newest first; total number in the header `X-Total-Count` / 400 if `page` < 0 or `size` is not 1–100. Optional: `status=NEW` for one status, `mine=true` for the tickets assigned to the technician, `technicianId=4` for the tickets of one technician, `active=true` for ASSIGNED and IN_PROGRESS | UR-01, UR-03, SR-18, SR-20, NFR-01 |
| `GET /api/tickets/{id}` | Any; a requester only own tickets | – | 200 ticket / 404 | UR-01, SR-14, SR-15, SR-18, SR-19 |
| `GET /api/tickets/{id}/history` | Same as above | – | 200 list of `{from, to, actorId, actorName, at, note}`, oldest first; for a requester the note of a handover has no reason / 404 | UR-07, SR-13, SR-22, SR-23 |
| `PUT /api/tickets/{id}/priority` | Supervisor | `{priority}` | 200 ticket / 409 if the ticket is CLOSED | SR-04 |
| `POST /api/tickets/{id}/assign` | Supervisor | `{technicianId}` | 200 ticket | SR-05 … SR-07 |
| `POST /api/tickets/{id}/reassign` | Supervisor | `{technicianId, reason}` | 200 ticket / 400 without a reason / 409 if the ticket is not ASSIGNED or IN_PROGRESS, belongs to this technician already or the technician has 5 open tickets | SR-23 |
| `POST /api/tickets/{id}/start` | Assigned technician | – | 200 ticket | SR-09 |
| `POST /api/tickets/{id}/resolve` | Assigned technician | `{note}` | 200 ticket | SR-09, SR-10 |
| `POST /api/tickets/{id}/reopen` | Own requester | – | 200 ticket | SR-11 |
| `POST /api/tickets/{id}/close` | Own requester or supervisor | – | 200 ticket | SR-12 |
| `GET /api/dashboard` | Supervisor | – | 200 `{open, unassigned, overdue, escalated, escalatedTicketIds, openPerTechnician}`; the ids are sorted from the oldest ticket | UR-06, SR-16, SR-19 |
| `GET /api/technicians` | Supervisor | – | 200 list of `{id, name, openTickets}`, sorted by name | SR-21 |
| `GET /api/me` | Any | – | 200 `{id, name, role}` of the logged-in user | SR-21 |
| `GET /api/rules` | Any | – | 200 `{maxOpenTicketsPerTechnician, maxReopens}`, the limits that the page shows | SR-06, SR-11, SR-21 |
| `POST /api/logout` | Any | – | 204, the session ends | SR-17, SR-21 |
| `GET /actuator/health` | Public | – | 200 `{"status":"UP"}` | NFR-03 |

Ticket response fields: `id, title, description, category, location, status, priority, requesterId, requesterName, technicianId, technicianName, createdAt, assignedAt, resolutionNote, resolvedAt, reopenCount, responseDeadline, overdue, escalated`.

A ticket of another requester gives 404 on every endpoint, also on the actions, so its existence is not revealed (SR-18).

### 5.2 User interface
The web page at `/` uses the API of §5.1 and contains no rules of its own; the server checks every action again.

| Role | Start page | Actions on a ticket |
| --- | --- | --- |
| Requester | Form to report a problem, list of own tickets | Confirm that it is fixed, open it again |
| Technician | List of the tickets assigned to them; all tickets on request | Start work, resolve with a note |
| Supervisor | Dashboard with escalated tickets and workload, list of all tickets | Set priority, assign, give to another technician, close |

Every ticket page shows the details and the history with names. An action that is not possible is not shown. The page works on a phone and on a computer. Text of users is shown as plain text, and the browser runs only scripts from the server (Content Security Policy). The usability is measured by NFR-02.

---

## 6. System models

| Model | Location |
| --- | --- |
| Use case diagram | [uml.md §1](../design/uml.md#1-use-case-diagram) |
| Class diagram | [uml.md §2](../design/uml.md#2-class-diagram-core-domain) |
| State diagram (Ticket) | [uml.md §3](../design/uml.md#3-state-diagram-ticket) |
| Sequence: assign (with limit-reached path) | [uml.md §4](../design/uml.md#4-sequence-diagram-assign-a-ticket-normal-and-limit-reached-paths) |
| Sequence: report (with invalid-input paths) | [uml.md §5](../design/uml.md#5-sequence-diagram-report-a-problem-normal-and-invalid-input-paths) |
| Architecture | [architecture.md](../design/architecture.md) |

---

## 7. Scenarios

### SC-01 Normal lifecycle with one reopen
- **Initial state:** Requester Sara, supervisor Selin and technician Tarik exist; Tarik has 2 open tickets.
- **Normal flow:**
  1. Sara reports "Projector in B204 does not turn on", category HARDWARE, location B204 → ticket T1, NEW.
  2. Selin sets priority HIGH (deadline = creation + 4 h) and assigns T1 to Tarik → ASSIGNED, Tarik has 3 open tickets.
  3. Tarik starts work → IN_PROGRESS, then resolves with note "Lamp replaced" → RESOLVED.
  4. The projector fails again; Sara reopens T1 → ASSIGNED to Tarik, reopen count 1.
  5. Tarik starts and resolves with note "Power board replaced" → RESOLVED.
  6. Sara closes T1 → CLOSED.
- **Exceptions:** In step 3 technician Deniz tries to resolve T1 → 403, T1 stays IN_PROGRESS. In step 3 Tarik sends a blank note → 400, T1 stays IN_PROGRESS.
- **Final state:** T1 CLOSED, reopen count 1, Tarik back to 2 open tickets; no further status change is accepted.
- **Requirements:** SR-01, SR-03 … SR-05, SR-09 … SR-12, SR-14. Acceptance test: `AcceptanceTest.sc01TicketIsReopenedOnceAndClosed`; also covered by `TicketApiIntegrationTest.ticketGoesThroughWholeLifecycle` (without reopen) and the domain tests.

### SC-02 Workload limit and concurrent assignment
- **Initial state:** Technician Tarik has 4 open tickets. Tickets T5 and T6 are NEW with priority set.
- **Normal flow:** Selin assigns T5 to Tarik → ASSIGNED, Tarik has 5. Selin tries to assign T6 to Tarik → 409 "technician already has 5 open tickets", T6 stays NEW and is assigned to Deniz instead.
- **Concurrent activity (alternative to the last step):** Two supervisors open T6 at the same time and both assign it, to Deniz or to different technicians. The first request succeeds. The second fails with 409: "cannot assign a ticket in status ASSIGNED" if it reads the ticket after the first one saved, or "the ticket was changed by someone else" if both read it before either saved (SR-07, `@Version`). T6 is assigned exactly once.
- **Concurrent activity with different tickets:** Two supervisors assign **different** tickets to Tarik at the same moment while he has 4. The second request waits until the first one is finished, counts 5 and gets 409. Before the fix of defect [D-02](../defects/defect-log.md) both could succeed.
- **Final state:** Tarik has at most 5 open tickets; every rejected ticket is unchanged.
- **Requirements:** SR-05, SR-06, SR-07. Acceptance test for the normal flow: `AcceptanceTest.sc02SixthOpenTicketGoesToAnotherTechnician`; the concurrent flows are covered by `ParallelAssignmentTest` (different tickets and the same ticket).

### SC-03 Overdue and escalated tickets on the dashboard
- **Initial state:** It is 09:00. Ticket T7 (no priority, so MEDIUM deadline 24 h) was created yesterday at 08:00 and is still NEW. Ticket T8 HIGH was created today at 05:00 and is NEW.
- **Normal flow:** Selin opens the dashboard → open 2, unassigned 2, overdue 1 (T7: deadline yesterday 08:00 + 24 h = today 08:00 < 09:00), escalated 0 (T7 counts as MEDIUM and is only 25 hours old). T8's deadline is exactly 09:00 → **not** overdue (SR-15 boundary) and not escalated (SR-19 boundary).
- **Exception:** At 09:01 T8 is overdue and escalated and its id is in the list of escalated tickets; when Selin assigns T8 it is neither, because only NEW tickets can be overdue or escalated.
- **Final state:** Dashboard counts match the ticket states; no ticket is changed by viewing the dashboard.
- **Requirements:** SR-14, SR-15, SR-16, SR-19. Acceptance test: `AcceptanceTest.sc03DashboardShowsOverdueAndEscalatedTickets`; also covered by `TicketDeadlineTest`, `TicketEscalationTest`, `DashboardSummaryTest` and `TicketApiIntegrationTest.dashboardShowsCountsToSupervisor`.

---

## 8. Non-functional requirements

NFR-01 … NFR-04 with measure, threshold and conditions: [requirements.md – Non-functional requirements](requirements.md#non-functional-requirements). The table shows the results.

| NFR | Measure | Status |
| --- | --- | --- |
| NFR-01 performance | p95 < 500 ms, 50 users, 1,000 tickets | **Passed** on 2026-12-29 and 2026-12-30: p95 between 49 and 92 ms in four runs with containers, see [performance test](../testing/performance-test.md) |
| NFR-02 usability | 4 of 5 participants within 2 min | **Passed** on 2026-12-31: 4 of 5 participants, see [usability test](../testing/usability-test.md) |
| NFR-03 health | `UP` within 60 s of `docker compose up` | Checked by `scripts/smoke-test.sh` in every CI run, limit 60 s; first local trial: 10 s after the start of the application container |
| NFR-04 privacy | 0 plaintext passwords | Checked by `StoredUserDataTest`: only BCrypt hashes, only name, email and role |

---

## 9. Acceptance criteria
Given–When–Then criteria for the functional Must requirements and the changed rules: [requirements.md – Acceptance criteria](requirements.md#acceptance-criteria-for-must-requirements-and-changed-rules). Requirement-to-test mapping: [requirements.md – Traceability to tests](requirements.md#traceability-system-requirements-to-tests).

---

## 10. Change history

| SRS version | Date | Change |
| --- | --- | --- |
| 0.1 | 2026-12-22 | First SRS, based on requirements register v1.1 (CR-00, CR-01) |
| 0.2 | 2026-12-27 | Updated to the implemented system: visibility, history, deadline, dashboard, paging, session login, lock for parallel assignments. No requirement changed |
| 0.3 | 2026-12-28 | Test deployment with Docker added to the status of NFR-01 and NFR-03. No requirement changed |
| 0.4 | 2026-12-28 | Client session 02: escalation (CR-02, SR-19), locked priority of closed tickets (CR-03), reopen above the workload limit (CR-05); AS-01, AS-02 and AS-06 confirmed |
| 0.5 | 2026-12-28 | Only requesters create tickets (CR-04); the dashboard lists the escalated tickets (CR-02); order of the checks for an assignment (defects D-04 and D-05) |
| 0.6 | 2026-12-28 | Web interface, filters for the ticket list and names of people (CR-06, SR-20 to SR-22); check for NFR-04 |
| 0.7 | 2026-12-28 | A supervisor can give a ticket to another technician (CR-07, SR-23); AS-07 added |
| 0.8 | 2026-12-28 | Reason for giving a ticket to another technician, filter by technician (CR-07) |
| 0.9 | 2026-12-29 | `GET /api/rules`: the page gets the limits from the server (defect D-07). No requirement changed |
| 0.10 | 2026-12-30 | Acceptance tests linked to the scenarios, result of the performance test (NFR-01), three details of AS-07 confirmed by the client. No requirement changed |
| 0.11 | 2026-12-31 | Decision authority, contact and conflicts of the stakeholders and the feasibility added. No requirement changed |
| 0.12 | 2026-12-31 | Client session 03: the reason of a handover is hidden from the requester (CR-08, SR-23); AS-07, SR-18 and SR-20 to SR-22 confirmed |
| 0.13 | 2026-12-31 | Result of the usability test (NFR-02). No requirement changed |

Requirement-level changes: [change-log.md](change-log.md).
