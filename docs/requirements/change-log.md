# Requirement Change Log

Changes after the first baseline (version 1.0, 2026-12-17).

| Request ID | Date | Requester | Reason | Affected requirements | Impact | Decision | Implementation status |
| --- | --- | --- | --- | --- | --- | --- | --- |
| CR-00 | 2026-12-17 | Team | First baseline created from interview 01 and document analysis 01 | All | – | Baseline 1.0 | – |
| CR-01 | 2026-12-22 | Team (while writing task cards) | "Open tickets per technician" in SR-16 was ambiguous: it could include RESOLVED tickets | SR-16 | Wording only; aligns the dashboard with the workload limit of SR-06 | Clarified as ASSIGNED or IN_PROGRESS (version 1.1) | Implemented (`DashboardSummary`, `GET /api/dashboard`) |
| CR-02 | 2026-12-28 | Client, [session 02](elicitation/interview-02.md) question 7 | A late HIGH ticket looks the same as every other late ticket; everyone says their request is urgent | SR-16, new SR-19; replaces the answer F4 of session 01 | New rule in `Ticket`, new field in the ticket answer and on the dashboard; no change in the database | Approved: HIGH after 4 hours, MEDIUM after 48 hours, LOW never | Approved, not implemented |
| CR-03 | 2026-12-28 | Client, session 02 question 5 | The priority of a CLOSED ticket could still be changed (gap G-4) | SR-04 | One new check in `Ticket.setPriority`; the API answers 409 | Approved: the priority of a CLOSED ticket is locked | Approved, not implemented |
| CR-04 | 2026-12-28 | Client, session 02 question 2 | Technicians and supervisors can create tickets (gap G-3) | UR-01, SR-01 | Role check in `Ticket.create` | Approved, but not one of the two changes the client chose for 1 January | Deferred to the next release |
| CR-05 | 2026-12-28 | Client, session 02 question 4 | SR-06 and SR-11 did not say what happens when a ticket is reopened and its technician already has 5 open tickets (gap G-2) | SR-06, SR-11 | Wording and one test; the code already works this way | Clarified: the ticket returns to the same technician, who may then have more than 5 | Approved, test open |
