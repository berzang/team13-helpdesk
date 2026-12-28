# Requirement Change Log

Changes after the first baseline (version 1.0, 2026-12-17).

| Request ID | Date | Requester | Reason | Affected requirements | Impact | Decision | Implementation status |
| --- | --- | --- | --- | --- | --- | --- | --- |
| CR-00 | 2026-12-17 | Team | First baseline created from interview 01 and document analysis 01 | All | – | Baseline 1.0 | – |
| CR-01 | 2026-12-22 | Team (while writing task cards) | "Open tickets per technician" in SR-16 was ambiguous: it could include RESOLVED tickets | SR-16 | Wording only; aligns the dashboard with the workload limit of SR-06 | Clarified as ASSIGNED or IN_PROGRESS (version 1.1) | Implemented (`DashboardSummary`, `GET /api/dashboard`) |
| CR-02 | 2026-12-28 | Client, [session 02](elicitation/interview-02.md) questions 7 and 11 | A late HIGH ticket looks the same as every other late ticket; everyone says their request is urgent | UR-06, SR-16, new SR-19; replaces the answer F4 of session 01 | New rule in `Ticket`, new field in the ticket answer and on the dashboard; no change in the database | Approved: HIGH after 4 hours, MEDIUM and no priority after 48 hours, LOW never | Implemented (`Ticket.isEscalated`, `GET /api/dashboard`) |
| CR-03 | 2026-12-28 | Client, session 02 question 5 | The priority of a CLOSED ticket could still be changed (gap G-4) | SR-04 | One new check in `Ticket.setPriority`; the API answers 409 | Approved: the priority of a CLOSED ticket is locked | Implemented (`Ticket.setPriority`) |
| CR-04 | 2026-12-28 | Client, session 02 question 2 | Technicians and supervisors can create tickets (gap G-3) | UR-01, SR-01 | Role check in `Ticket.create` | Approved, but not one of the two changes the client chose for 1 January | Deferred to the next release |
| CR-05 | 2026-12-28 | Client, session 02 question 4 | SR-06 and SR-11 did not say what happens when a ticket is reopened and its technician already has 5 open tickets (gap G-2) | SR-06, SR-11 | Wording and one test; the code already works this way | Clarified: the ticket returns to the same technician, who may then have more than 5 | Test added, no code change |

## Changed rules and their tests

| | CR-02 Escalation | CR-03 Priority of a closed ticket |
| --- | --- | --- |
| Original rule | F4 in session 01: an overdue ticket is shown as overdue on the dashboard, no other action | SR-04 v1.0: a supervisor sets or changes the priority, in every state |
| New rule | SR-19: HIGH tickets after 4 hours and MEDIUM tickets after 48 hours are also escalated; SR-16 v1.2 shows their number | SR-04 v1.2: the priority of a CLOSED ticket cannot be changed |
| New tests | `TicketEscalationTest` (8 tests), `DashboardSummaryTest.escalatedTicketsAreCountedSeparatelyFromOverdueTickets`, API `escalatedTicketIsShownInTicketAndOnDashboard` | `TicketReopenCloseTest.priorityOfClosedTicketCannotBeChanged`, `priorityOfResolvedTicketCanStillBeChanged`, API `priorityOfClosedTicketReturnsConflict` |
| Replaced tests | None. The overdue rule (SR-15) did not change, so its tests stay | None. No test expected the old behavior; that is why gap G-4 was only found on the running application |
| Failed before the code | [CR-02-red.txt](../tdd/CR-02-red.txt) | [CR-03-red.txt](../tdd/CR-03-red.txt) |
| Regression | [CR-02-green.txt](../tdd/CR-02-green.txt): all 132 tests pass | [CR-03-green.txt](../tdd/CR-03-green.txt): all 122 tests pass |
