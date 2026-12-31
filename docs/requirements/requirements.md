# Requirements Register

| | |
| --- | --- |
| Version | 1.7 |
| Date | 2026-12-31 |
| Status | Accepted by the client with conditions in session 03; some team details still *Proposed* |
| Sources | [Interview 01](elicitation/interview-01.md) (INT-01), [Session 02](elicitation/interview-02.md) (INT-02), [Session 03](elicitation/interview-03.md) (INT-03), [Document analysis 01](elicitation/document-analysis-01.md) (DA), [Simulated client profile](elicitation/simulated-client-profile.md) (RC), project proposal (PROP) |
| Change history | [change-log.md](change-log.md) |

**Validation note.** Requirements marked *Proposed* contain details the team added that were not discussed in interview 01 (field lengths, assigning only after priority, default deadline before priority, history, visibility, concurrency, health check, password storage, lists and web interface). Session 02 confirmed which fields are required (SR-01) and that the deadline starts at the creation (SR-14), so both are *Approved*. Their team details (field lengths, default deadline before priority) were not discussed. In session 03 the client confirmed the visibility (SR-18), the lists (SR-20), the web page (SR-21) and the names (SR-22). The rows that are still *Proposed* were not discussed with the client.

**Conventions.** "shall" marks a mandatory requirement. Priority uses MoSCoW: **M**ust, **S**hould, **C**ould. Status values: Proposed, Approved, Implemented, Verified, Changed, Rejected. Verification methods: UT unit test, IT integration test, AT acceptance test, LT load test, UST usability test, INS inspection.

**Classification.** Each requirement has a level (User or System) and a type (Functional or Non-functional). Organizational development requirements are listed separately and are not product functionality.

---

## User requirements

| ID | Statement | Type | Source | Rationale | Priority | Depends on | Status | Ver. | Verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| UR-01 | A requester shall be able to report an IT problem and follow its status until it is closed. | F | INT-01 J1, INT-02 Q2 | Requests get lost today (RC) | M | – | Approved | 1.0 | AT |
| UR-02 | A supervisor shall be able to set the priority of a reported problem and assign it to a technician. | F | INT-01 C2, D1 | Urgent work must be handled first; one person dispatches | M | UR-01 | Approved | 1.0 | AT |
| UR-03 | A technician shall be able to see the problems assigned to them, work on them and record how each was resolved. | F | INT-01 E1, E2 | Clear ownership; resolution must be documented | M | UR-02 | Approved | 1.0 | AT |
| UR-04 | A requester shall be able to confirm that a problem is fixed, or reopen it a limited number of times if it is not. | F | INT-01 E3, E4 | Tickets were closed while the problem remained (RC) | M | UR-03 | Approved | 1.0 | AT |
| UR-05 | A supervisor shall be able to see which reported problems have not been answered within the agreed time. | F | INT-01 F1–F4 | Measurable service level (PROP) | S | UR-02 | Approved | 1.0 | AT |
| UR-06 | A supervisor shall be able to see at a glance the open, unassigned, overdue and escalated problems and each technician's workload. | F | INT-01 G1; INT-02 Q7 (CR-02) | Fair workload; daily overview | S | UR-05 | Changed | 1.2 | AT |
| UR-07 | Every change to a problem's status shall be traceable to the person who made it and the time it happened. | F | PROP, RC | Accountability; supports UR-04 disputes | S | UR-01 | Proposed | 1.0 | AT |

---

## System requirements

### Ticket creation and classification

| ID | Statement | Type | Source | Rationale | Priority | Depends on | Status | Ver. | Verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| SR-01 | Only a requester shall create a ticket. The system shall create it only when title (1–100 characters after trimming), description (1–2000 characters), category and location (1–50 characters) are present and valid; otherwise it shall reject the request with a field error and create no ticket. | F | INT-02 Q2 (CR-04), Q3, INT-01 B3 | Complete, usable tickets; the requester can confirm or reopen every ticket | M | UR-01 | Changed | 1.3 | UT, IT |
| SR-02 | The category shall be one of HARDWARE, SOFTWARE, NETWORK or ACCOUNT. | F | INT-01 C1 | Fixed list keeps reporting simple | M | SR-01 | Approved | 1.0 | UT |
| SR-03 | A newly created ticket shall have status NEW, no priority, no assigned technician, a reopen count of 0 and the creation time recorded. | F | INT-01 E1 | Defined initial state | M | SR-01 | Approved | 1.0 | UT |
| SR-04 | Only a supervisor shall set or change a ticket's priority, which shall be LOW, MEDIUM or HIGH; a request from any other role shall be rejected and leave the ticket unchanged. The priority of a CLOSED ticket shall not be changed. | F | INT-01 C2, C3; INT-02 Q5 (CR-03) | Resolves the urgency conflict; a closed ticket is a record | M | SR-03 | Changed | 1.2 | UT, IT |

### Assignment

| ID | Statement | Type | Source | Rationale | Priority | Depends on | Status | Ver. | Verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| SR-05 | Only a supervisor shall assign a NEW ticket to a technician, and only after its priority is set; on success the status shall become ASSIGNED and the assignment time shall be recorded. | F | INT-01 D1, F2 | Assignment is the "response" | M | SR-04 | Proposed | 1.0 | UT, IT |
| SR-06 | The system shall reject an assignment that would give a technician more than 5 open tickets (status ASSIGNED or IN_PROGRESS); the ticket shall stay unchanged. A reopened ticket is not a new assignment: it returns to its technician even if this technician then has more than 5. | F | INT-01 D2; INT-02 Q4 (CR-05) | Fair, realistic workload | M | SR-05 | Changed | 1.2 | UT, IT |
| SR-07 | When two assignment requests for the same ticket or the same technician arrive at the same time, the system shall apply at most one that keeps SR-05 and SR-06 true and reject the other. | F | PROP, course guide (concurrency) | Two supervisors working at once | S | SR-06 | Proposed | 1.0 | IT |
| SR-23 | A supervisor shall be able to give a ticket in status ASSIGNED or IN_PROGRESS to another technician; the status shall become ASSIGNED, the limit of SR-06 shall apply to the new technician, the first assignment time shall stay, and the history shall name both technicians and the reason. The reason (1–200 characters) is required and shall be shown only to technicians and supervisors; the requester shall see the names without the reason. The same technician and every other status shall be rejected. | F | INT-02 Q12 (CR-07), INT-03 Q1, Q6 (CR-08); details: AS-07 | A ticket must not be stuck when a technician is ill | S | SR-05, SR-06 | Changed | 1.7 | UT, IT |

### Status workflow

| ID | Statement | Type | Source | Rationale | Priority | Depends on | Status | Ver. | Verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| SR-08 | The system shall allow only the status changes in the [transition table](#status-transition-table); any other change shall be rejected and leave the ticket unchanged. | F | INT-01 E1, E5 | Predictable lifecycle | M | SR-03 | Approved | 1.0 | UT |
| SR-09 | Only the assigned technician shall move a ticket from ASSIGNED to IN_PROGRESS and from IN_PROGRESS to RESOLVED. | F | INT-01 E2 | Clear ownership | M | SR-08 | Approved | 1.0 | UT, IT |
| SR-10 | The system shall reject a change to RESOLVED unless a resolution note of 1–1000 characters (after trimming) is given. | F | INT-01 E2 | Documented fixes | M | SR-09 | Approved | 1.0 | UT |
| SR-11 | Only the ticket's requester shall reopen it, only while it is RESOLVED, and at most 2 times; a reopen shall increase the reopen count by 1 and set the status to ASSIGNED with the same technician; a third reopen shall be rejected and the ticket shall stay RESOLVED. | F | INT-01 E3, DA-4 | Problems not really fixed must return, but not endlessly | M | SR-10 | Approved | 1.0 | UT, IT |
| SR-12 | A RESOLVED ticket shall become CLOSED when its requester confirms the resolution or a supervisor closes it; a CLOSED ticket shall accept no further status changes. | F | INT-01 E4, DA-4 | Final state | M | SR-11 | Approved | 1.0 | UT |
| SR-13 | Every status change shall be stored in the ticket history with the previous status, new status, acting user, time and note. | F | UR-07 | Traceability | S | SR-08 | Proposed | 1.0 | UT, IT |

### Deadlines and dashboard

| ID | Statement | Type | Source | Rationale | Priority | Depends on | Status | Ver. | Verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| SR-14 | The response deadline shall be the creation time plus 4 hours (HIGH), 24 hours (MEDIUM) or 72 hours (LOW) in calendar hours; until a priority is set, the MEDIUM target shall apply. | F | INT-01 F1, F3; INT-02 Q6 | Agreed service level | S | SR-04 | Approved | 1.0 | UT |
| SR-15 | A ticket shall be overdue when it is still NEW after its response deadline; a ticket checked exactly at the deadline shall not be overdue. | F | INT-01 F2, F4 | Defined boundary | S | SR-14 | Approved | 1.0 | UT |
| SR-16 | The dashboard shall show the number of open tickets (not CLOSED), unassigned tickets (NEW), overdue tickets, escalated tickets, and open tickets per technician (ASSIGNED or IN_PROGRESS, as in SR-06). It shall also list the ids of the escalated tickets, oldest first. | F | INT-01 G1; INT-02 Q7 (CR-02) | Daily overview | S | SR-15, SR-19 | Changed | 1.3 | UT, IT, AT |
| SR-19 | A ticket shall be escalated when it is still NEW more than 4 hours (HIGH) or more than 48 hours (MEDIUM) after its creation; a LOW ticket shall never be escalated. Exactly at the limit a ticket shall not be escalated. Until a priority is set, the MEDIUM rule shall apply. Escalation shall not change the priority. | F | INT-02 Q7, Q11 (CR-02) | Urgent work must stand out from other late work | S | SR-14 | Approved | 1.2 | UT, IT |

### Lists and web interface

| ID | Statement | Type | Source | Rationale | Priority | Depends on | Status | Ver. | Verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| SR-20 | The ticket list shall be limited to one status when the user chooses a status, to the technician's own tickets when a technician asks for them, and to all or only the active tickets (ASSIGNED or IN_PROGRESS) of one technician; a filter shall never show a requester the tickets of others. | F | UR-03 (CR-06), INT-02 Q12 (CR-07) | A technician must find the own work without searching; a supervisor must see the work of an absent technician | S | SR-18 | Changed | 1.6 | IT |
| SR-21 | The system shall offer a web page on which each role can do everything that the role is allowed to do; the page shall show only the actions that are possible for this user and ticket. A supervisor shall see the technicians with their number of open tickets. | F | UR-01 … UR-06, NFR-02 (CR-06), INT-03 Q1 | Requesters cannot be expected to use an API | M | SR-17 | Approved | 1.4 | IT, INS |
| SR-22 | A ticket and its history shall show the names of the requester, the technician and the person who made each change. | F | UR-07 (CR-06), INT-03 Q2 | A number does not tell a user who acted | S | SR-13 | Approved | 1.4 | IT |

### Users and access

| ID | Statement | Type | Source | Rationale | Priority | Depends on | Status | Ver. | Verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| SR-17 | Every user shall have exactly one role: REQUESTER, TECHNICIAN or SUPERVISOR; requests without a valid login shall be rejected. | F | INT-01 H1 | Role-based rules need identity | M | – | Approved | 1.0 | IT |
| SR-18 | A requester shall see only their own tickets; technicians and supervisors shall see all tickets. | F | INT-03 Q5 | Privacy of requests | S | SR-17 | Approved | 1.0 | IT |

---

## Non-functional requirements

| ID | Statement | Level | Measure and threshold | Conditions | Source | Priority | Status | Ver. | Verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| NFR-01 | The ticket list shall respond quickly under peak load. | System | 95th percentile response time of `GET /api/tickets` (first page, 20 items) **< 500 ms** | 1,000 tickets in the database; 50 concurrent virtual users for 60 s; Docker Compose test environment on a team laptop (spec recorded with the result) | INT-01 I1 | S | Approved | 1.0 | LT |
| NFR-02 | A new requester shall be able to report a problem without help. | User | At least **4 of 5** participants submit a valid ticket within **2 minutes**, first attempt, no help | Participants: students outside the team who have not seen the system; task: "report that the projector in room B204 does not turn on" | RC (simple tool), INT-03 Q6 | S | Approved | 1.0 | UST |
| NFR-03 | The deployed system shall report its health. | System | `GET /actuator/health` returns `UP` within **60 s** of `docker compose up` | Docker Compose test environment; checked by the smoke test in every CI run on main | PROP | M | Proposed | 1.0 | IT (CI smoke test) |
| NFR-04 | The system shall store no passwords in readable form and only necessary personal data. | System | **0** plaintext passwords in the database (hashed with BCrypt); user records hold only name, email and role | Inspection of the schema and a test reading stored users | RC (privacy) | M | Proposed | 1.0 | INS, IT |

---

## Organizational development requirements

| ID | Statement | Source | Verification |
| --- | --- | --- | --- |
| ORG-01 | Every change to `main` shall go through a pull request with at least one approving review by another member and a green CI run. | Course guide §6 | INS (GitHub history) |
| ORG-02 | Business rules in the domain layer shall be developed test-first (Red–Green–Refactor) and reach at least 80 % line coverage. | Course guide §7 | INS (commits), JaCoCo report |
| ORG-03 | Only synthetic data shall be used; no credentials shall be committed. | Course guide §6 | INS |

---

## Status transition table

| From | To | Allowed actor | Extra condition | Requirement |
| --- | --- | --- | --- | --- |
| NEW | ASSIGNED | Supervisor | Priority set; technician has < 5 open tickets | SR-05, SR-06 |
| ASSIGNED, IN_PROGRESS | ASSIGNED (reassign) | Supervisor | Another technician with < 5 open tickets | SR-23 |
| ASSIGNED | IN_PROGRESS | Assigned technician | – | SR-09 |
| IN_PROGRESS | RESOLVED | Assigned technician | Resolution note present | SR-09, SR-10 |
| RESOLVED | ASSIGNED (reopen) | Requester of the ticket | Reopen count < 2 | SR-11 |
| RESOLVED | CLOSED | Requester of the ticket or supervisor | – | SR-12 |

Every other combination is rejected (SR-08).

---

## Acceptance criteria for Must requirements and changed rules

| Req. | Given | When | Then |
| --- | --- | --- | --- |
| SR-01 | A requester is logged in | they submit a ticket with an empty title | the request is rejected with an error on `title` and no ticket is created |
| SR-01 | A requester is logged in | they submit a ticket with a 100-character title and all other fields valid | a ticket with status NEW is created |
| SR-01 | A technician or a supervisor is logged in | they submit a valid ticket | the request is rejected as not allowed and no ticket is created |
| SR-02 | A requester is logged in | they submit a ticket with category PRINTER | the request is rejected with an error that lists the four allowed categories and no ticket is created |
| SR-03 | A requester is logged in | they submit a valid ticket | the ticket has status NEW, no priority, no technician, reopen count 0 and the current time as creation time |
| SR-04 | Ticket T1 is NEW | the requester tries to set priority HIGH | the request is rejected and T1 has no priority |
| SR-04 | Ticket T1 is CLOSED with priority LOW | a supervisor sets priority HIGH | the request is rejected and T1 keeps priority LOW |
| SR-05 | Ticket T1 is NEW with no priority | a supervisor assigns it to technician Ali | the request is rejected and T1 stays NEW |
| SR-06 | Technician Ali has 5 tickets in ASSIGNED or IN_PROGRESS | a supervisor assigns NEW ticket T6 to Ali | the request is rejected and T6 stays NEW |
| SR-06 | Technician Ali has 4 open tickets | a supervisor assigns NEW ticket T5 to Ali | T5 becomes ASSIGNED to Ali and its assignment time is recorded |
| SR-06, SR-11 | Technician Ali has 5 open tickets; T1 is RESOLVED and belongs to Ali | the requester reopens T1 | T1 becomes ASSIGNED to Ali, who now has 6 open tickets |
| SR-23 | T1 is IN_PROGRESS with technician Ali; technician Mert has 4 open tickets | a supervisor gives T1 to Mert with the reason "not available" | T1 is ASSIGNED to Mert, the history names Ali, Mert and the reason, and Ali can no longer resolve T1 |
| SR-23 | T1 is ASSIGNED to Ali; technician Mert has 5 open tickets | a supervisor gives T1 to Mert | the request is rejected and T1 stays with Ali |
| SR-23 | T1 is ASSIGNED to Ali | a supervisor gives T1 to Mert without a reason | the request is rejected with "reason is required" and T1 stays with Ali |
| SR-23 | T1 was given from Ali to Mert with the reason "Ali is ill" | the requester of T1 reads the history | they see that T1 went from Ali to Mert, but not the reason; technicians and supervisors see the reason |
| SR-20 | Ali has one ASSIGNED, one IN_PROGRESS and one RESOLVED ticket | a supervisor lists the active tickets of Ali | the list contains the first two |
| SR-08 | Ticket T1 is NEW | anyone tries to set it to RESOLVED | the request is rejected and T1 stays NEW |
| SR-09 | Ticket T1 is IN_PROGRESS assigned to Ali | technician Mert tries to resolve it | the request is rejected and T1 stays IN_PROGRESS |
| SR-10 | Ticket T1 is IN_PROGRESS assigned to Ali | Ali resolves it with a blank note | the request is rejected and T1 stays IN_PROGRESS |
| SR-11 | Ticket T1 is RESOLVED with reopen count 1 | its requester reopens it | T1 becomes ASSIGNED to the same technician with reopen count 2 |
| SR-11 | Ticket T1 is RESOLVED with reopen count 2 | its requester reopens it | the request is rejected, T1 stays RESOLVED with reopen count 2 |
| SR-12 | Ticket T1 is CLOSED | its requester tries to reopen it | the request is rejected and T1 stays CLOSED |
| SR-16, SR-19 | HIGH ticket T1 is NEW and was created exactly 4 hours ago | the supervisor opens the dashboard | T1 is not counted as escalated; one second later it is |
| SR-16, SR-19 | MEDIUM ticket T2 is NEW and was created 25 hours ago | the supervisor opens the dashboard | T2 is counted as overdue but not as escalated |
| SR-16, SR-19 | T3 (no priority, 3 days old) and T1 (HIGH, 5 hours old) are escalated, T2 is not | the supervisor opens the dashboard | the list of escalated tickets is T3, T1 |
| SR-17 | No user is logged in | a request to list tickets is sent | the request is rejected as unauthenticated |

---

## Traceability: user to system requirements

| User requirement | System requirements |
| --- | --- |
| UR-01 | SR-01, SR-02, SR-03, SR-17, SR-18, SR-21 |
| UR-02 | SR-04, SR-05, SR-06, SR-07, SR-23 |
| UR-03 | SR-08, SR-09, SR-10, SR-20 |
| UR-04 | SR-11, SR-12 |
| UR-05 | SR-14, SR-15, SR-19 |
| UR-06 | SR-16, SR-19 |
| UR-07 | SR-13, SR-22 |

---

## Traceability: system requirements to tests

State on 2026-12-31. API = `TicketApiIntegrationTest`.

| Requirement | Tests |
| --- | --- |
| UR-01, UR-02, UR-03, UR-04 | Acceptance: `AcceptanceTest.sc01TicketIsReopenedOnceAndClosed` |
| UR-02 (workload) | Acceptance: `AcceptanceTest.sc02SixthOpenTicketGoesToAnotherTechnician` |
| UR-05, UR-06 | Acceptance: `AcceptanceTest.sc03DashboardShowsOverdueAndEscalatedTickets` |
| UR-07 | `TicketHistoryTest`, API `historyListsStatusChangesInOrder`, `ticketAndHistoryShowNamesOfPeople` |
| SR-01 | `TicketTest` (incl. exactly 100, 2000 and 50 characters), `onlyRequesterCanCreateTicket`, API `rejectsInvalidTicketWithBadRequest`, `onlyRequesterAccountsCanCreateTickets` |
| SR-02 | `TicketTest.rejectsMissingCategory`, API `rejectsUnknownCategoryWithClearMessage` |
| SR-03 | `TicketTest.newTicketStartsAsNewWithoutPriorityOrTechnician`, API `requesterCreatesTicketThatIsStored` |
| SR-04 | `TicketAssignmentTest` (priority tests), `TicketReopenCloseTest.priorityOfClosedTicketCannotBeChanged`, API `priorityOfClosedTicketReturnsConflict`, `requesterCannotSetPriority`, `rejectsUnknownPriorityWithClearMessage` |
| SR-05 | `TicketAssignmentTest`, API `ticketGoesThroughWholeLifecycle`, `rejectsAssignmentWithoutValidTechnicianIdWithClearMessage`, `assignmentByOtherRolesDoesNotRevealWhichUsersExist` |
| SR-06 | `TicketAssignmentTest` (4 and 5 open tickets), API `rejectsSixthOpenTicketForTechnicianWithConflict`, `reopenedTicketReturnsToTechnicianWhoAlreadyHasFiveOpenTickets` |
| SR-07 | `ParallelAssignmentTest.secondAssignmentIsRejectedWhileFirstOneIsNotCommitted` (same technician), `sameTicketIsAssignedOnlyOnce` (same ticket) |
| SR-08 | `TicketAssignmentTest`, `TicketWorkflowTest`, `TicketReopenCloseTest` (wrong-status tests, incl. `cannotResolveNewTicket`) |
| SR-09, SR-10 | `TicketWorkflowTest`, API `ticketGoesThroughWholeLifecycle` |
| SR-11 | `TicketReopenCloseTest`, API `reopenedTicketReturnsToTechnicianWhoAlreadyHasFiveOpenTickets` |
| SR-12 | `TicketReopenCloseTest`, API `ticketGoesThroughWholeLifecycle` |
| SR-13 | `TicketHistoryTest`, API `statusHistoryIsStoredInDatabase`, `historyListsStatusChangesInOrder` |
| SR-14, SR-15 | `TicketDeadlineTest`, API `ticketShowsResponseDeadlineOfItsPriority`, `onlyUnansweredTicketAfterItsDeadlineIsOverdue` |
| SR-16 | `DashboardSummaryTest`, API `dashboardShowsCountsToSupervisor`, `dashboardListsEscalatedTicketsOldestFirst`, `dashboardIsForbiddenForOtherRoles` |
| SR-19 | `TicketEscalationTest`, `DashboardSummaryTest.escalatedTicketsAreCountedSeparatelyFromOverdueTickets`, API `escalatedTicketIsShownInTicketAndOnDashboard` |
| SR-17 | API `rejectsRequestWithoutLogin`, `LoginSessionTest` |
| SR-18 | `TicketVisibilityTest`, API `requesterCannotOpenTicketOfAnotherRequester`, `actionOnTicketOfAnotherRequesterReturnsNotFound`, `historyOfAnotherRequesterReturnsNotFound`, `requesterListContainsOnlyOwnTickets`, `technicianAndSupervisorSeeTicketsOfAllRequesters` |
| NFR-01 | API `listReturnsTwentyNewestTicketsByDefault`, `listReturnsRequestedPage`, `sessionOfFirstRequestReplacesPasswordCheck`; [performance test](../testing/performance-test.md) passed |
| NFR-03 | API `healthCheckIsPublic`, `scripts/smoke-test.sh` in CI |
| SR-20 | API `technicianListsOnlyTicketsAssignedToThem`, `listIsFilteredByStatus`, `statusFilterNeverShowsTicketsOfOtherRequesters`, `rejectsUnknownStatusFilterWithClearMessage`, `supervisorListsActiveTicketsOfOneTechnician`, `technicianFilterNeverShowsTicketsOfOtherRequesters` |
| SR-21 | `WebInterfaceTest` (incl. `pageGetsTheLimitsOfTheRulesFromTheServer`); `BrowserTest` in Chrome ([browser test](../testing/browser-test.md)); page also checked by hand with all three roles |
| SR-22 | `WebInterfaceTest.ticketAndHistoryShowNamesOfPeople`, `BrowserTest.ticketIsReportedAssignedReopenedAndClosed` |
| SR-23 | `TicketReassignTest`, API `supervisorReassignsTicketInProgressAndHistoryNamesBothTechnicians`, `reassignmentChecksRoleAndTechnicianLikeAssignment`, `requesterSeesHandoverAndSolutionButNotTheReason`; `BrowserTest.reasonOfHandoverIsHiddenFromTheRequester`; at the same time: `ParallelAssignmentTest.reassignmentIsRejectedWhileLastFreePlaceIsTaken`, `previousTechnicianCannotStartWorkWhileTicketIsReassigned` |
| NFR-02 | [Usability test](../testing/usability-test.md) passed: 4 of 5 participants |
| NFR-04 | `StoredUserDataTest` |
