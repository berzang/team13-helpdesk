# Requirement Change Log

Changes after the first baseline (version 1.0, 2026-12-17).

| Request ID | Date | Requester | Reason | Affected requirements | Impact | Decision | Implementation status |
| --- | --- | --- | --- | --- | --- | --- | --- |
| CR-00 | 2026-12-17 | Team | First baseline created from interview 01 and document analysis 01 | All | – | Baseline 1.0 | – |
| CR-01 | 2026-12-22 | Team (while writing task cards) | "Open tickets per technician" in SR-16 was ambiguous: it could include RESOLVED tickets | SR-16 | Wording only; aligns the dashboard with the workload limit of SR-06 | Clarified as ASSIGNED or IN_PROGRESS (version 1.1) | Implemented (`DashboardSummary`, `GET /api/dashboard`) |
| CR-02 | 2026-12-28 | Client, [session 02](elicitation/interview-02.md) questions 7 and 11 | A late HIGH ticket looks the same as every other late ticket; everyone says their request is urgent | UR-06, SR-16, new SR-19; replaces the answer F4 of session 01 | New rule in `Ticket`, new field in the ticket answer; number and list of the tickets on the dashboard; no change in the database | Approved: HIGH after 4 hours, MEDIUM and no priority after 48 hours, LOW never | Implemented (`Ticket.isEscalated`, `GET /api/dashboard`) |
| CR-03 | 2026-12-28 | Client, session 02 question 5 | The priority of a CLOSED ticket could still be changed (gap G-4) | SR-04 | One new check in `Ticket.setPriority`; the API answers 409 | Approved: the priority of a CLOSED ticket is locked | Implemented (`Ticket.setPriority`) |
| CR-04 | 2026-12-28 | Client, session 02 question 2 | Technicians and supervisors can create tickets (gap G-3) | SR-01 | Role check in `Ticket.create`; the API answers 403 | Approved. The client chose CR-02 and CR-03 first, so this change came after them | Implemented (`Ticket.create`) |
| CR-05 | 2026-12-28 | Client, session 02 question 4 | SR-06 and SR-11 did not say what happens when a ticket is reopened and its technician already has 5 open tickets (gap G-2) | SR-06, SR-11 | Wording and one test; the code already works this way | Clarified: the ticket returns to the same technician, who may then have more than 5 | Test added, no code change |
| CR-06 | 2026-12-28 | Team | The web interface was planned but not described, UR-03 had no list of own tickets, and tickets showed numbers instead of names | New SR-20, SR-21, SR-22; NFR-02 can now be checked | Static page, three new endpoints, two filters, names in the answers; no change in the database | Accepted by the team; to be confirmed by the client in the acceptance session | Implemented |

## Changed rules and their tests

| | CR-02 Escalation | CR-03 Priority of a closed ticket | CR-04 Creating tickets |
| --- | --- | --- | --- |
| Original rule | F4 in session 01: an overdue ticket is shown as overdue on the dashboard, no other action | SR-04 v1.0: a supervisor sets or changes the priority, in every state | SR-01 v1.0: every logged-in user creates tickets; the role was not mentioned |
| New rule | SR-19: HIGH tickets after 4 hours and MEDIUM tickets after 48 hours are also escalated; SR-16 v1.3 shows their number and which tickets they are | SR-04 v1.2: the priority of a CLOSED ticket cannot be changed | SR-01 v1.3: only a requester creates tickets |
| New tests | `TicketEscalationTest` (8 tests), `DashboardSummaryTest.escalatedTicketsAreCountedSeparatelyFromOverdueTickets`, API `escalatedTicketIsShownInTicketAndOnDashboard`, `dashboardListsEscalatedTicketsOldestFirst` | `TicketReopenCloseTest.priorityOfClosedTicketCannotBeChanged`, `priorityOfResolvedTicketCanStillBeChanged`, API `priorityOfClosedTicketReturnsConflict` | `TicketTest.onlyRequesterCanCreateTicket`, API `onlyRequesterAccountsCanCreateTickets` |
| Replaced tests | None. The overdue rule (SR-15) did not change, so its tests stay | None. No test expected the old behavior; that is why gap G-4 was only found on the running application | None. No test created a ticket with another role |
| Failed before the code | [CR-02-red.txt](../tdd/CR-02-red.txt), [CR-02-list-red.txt](../tdd/CR-02-list-red.txt) | [CR-03-red.txt](../tdd/CR-03-red.txt) | [CR-04-red.txt](../tdd/CR-04-red.txt) |
| Regression | [CR-02-green.txt](../tdd/CR-02-green.txt): all 132 tests pass; [CR-02-list-green.txt](../tdd/CR-02-list-green.txt): all 143 tests pass | [CR-03-green.txt](../tdd/CR-03-green.txt): all 122 tests pass | [CR-04-green.txt](../tdd/CR-04-green.txt): all 142 tests pass |
