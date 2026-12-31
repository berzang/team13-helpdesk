# UML Models

| | |
| --- | --- |
| Version | 0.6 |
| Date | 2026-12-31 |
| Based on | [Requirements register v1.7](../requirements/requirements.md), code after TDD cycle 26 (branch `KAN-39-client-conditions`) |

The diagrams are stored with the code in [diagrams](diagrams). The use case diagram is an SVG file; the others are written in Mermaid (`.mmd`) and exported as images, so every change is visible in the Git history. Everything shown in version 0.6 is implemented. How the models changed is listed in the [Model history](#model-history).

---

## 1. Use case diagram

![Use case diagram](diagrams/use-case.svg)

Every use case includes *Log in* (SR-17); only three include arrows are drawn to keep the diagram readable.

| Use case | Actor | Requirements |
| --- | --- | --- |
| Report problem | Requester | UR-01, SR-01, SR-02, SR-03 |
| View tickets | Requester (own tickets), Technician, Supervisor | UR-01, UR-05, SR-14, SR-15, SR-18, SR-19 |
| Set priority | Supervisor | UR-02, SR-04 |
| Assign ticket (also give it to another technician) | Supervisor | UR-02, SR-05, SR-06, SR-07, SR-23 |
| Start work, Resolve with note | Technician (assigned) | UR-03, SR-09, SR-10 |
| Reopen ticket | Requester (own ticket) | UR-04, SR-11 |
| Close ticket | Requester (own ticket), Supervisor | UR-04, SR-12 |
| View dashboard | Supervisor | UR-05, UR-06, SR-14, SR-15, SR-16, SR-19 |
| View ticket history | Everyone who may see the ticket (assumption: SR-13 does not say who may read it) | UR-07, SR-13, SR-18 |

The diagram shows **who may start** a use case. It does not define the full authorization policy; the exact rules (for example "only the assigned technician", "only the own requester") are in the system requirements and the transition table.

---

## 2. Class diagram (core domain)

Only domain and persistence classes that carry project decisions are shown, and of the simple getters only `getHistory`; Spring framework classes are left out.

![Class diagram of the core domain](diagrams/class.png)

Source: [class.mmd](diagrams/class.mmd)

**Decisions shown in the diagram**

- **Rules live in `Ticket`.** Every state-changing method checks *who* acts (`NotAllowedException` → 403) and *whether the rule allows it* (`TicketRuleException` → 409) before it changes any field. A rejected request therefore leaves the ticket unchanged (SR-04, SR-06, SR-08).
- **`Actor` instead of `UserAccount` in the domain.** The domain only needs id and role; it never sees email or password hash (NFR-04) and can be tested without a database.
- **References by id.** `Ticket` stores `requesterId` and `technicianId` instead of object references, and `StatusChange` stores `actorId`. The multiplicities above are the logical relationships; the code keeps the aggregate small and avoids loading users for every ticket.
- **Workload is passed in.** `assign` receives the technician's current open-ticket count from the service, so the domain stays free of queries and the 5-ticket boundary is unit-tested (SR-06).
- **Time is passed in.** Every status method takes `Instant now`; tests use fixed times and check the SR-14/SR-15 deadline boundaries exactly.
- **The deadline is calculated, not stored.** `getResponseDeadline` adds the response time of the priority (4, 24 or 72 hours) to the creation time. A new priority therefore changes the deadline at once and no second value can become wrong.
- **Escalation is calculated too.** `isEscalated` compares the age of a NEW ticket with the escalation time of its priority (HIGH 4 hours, MEDIUM 48 hours, LOW none). It does not change the priority, because only the supervisor sets it (SR-04, SR-19).
- **The history belongs to the ticket.** `StatusChange` has no identity of its own (composition). One private method changes the status and adds the entry, so no status change can miss the history (SR-13). `getHistoryFor` leaves out the reason of a handover when the viewer is a requester (SR-23, CR-08).
- **Visibility is a rule of the ticket.** `isVisibleTo` decides who may see it (SR-18); the service turns "not visible" into 404.
- **`version`** is the optimistic-locking field. It protects one ticket against two changes at the same time; the limit of a technician needs the lock shown in [§4](#4-sequence-diagram-assign-a-ticket-normal-and-limit-reached-paths) (SR-07).

---

## 3. State diagram: Ticket

![State diagram of a ticket](diagrams/state.png)

Source: [state.mmd](diagrams/state.mmd)

- Any event not drawn from a state is rejected with 409 and the ticket keeps its state (SR-08). Example: `close` in ASSIGNED.
- If the state fits but the **actor** is wrong, the request is rejected with 403 (for example another technician calls `start`). Another requester gets 404 for every action, because the ticket is hidden from them (SR-18). `start`, `resolve`, `reopen` and `close` check the state first; `assign` checks the role first.
- A missing or too long resolution note is invalid input: 400, and the ticket stays IN_PROGRESS (SR-10).
- `setPriority` is not a transition. It is accepted in every state except CLOSED, where it gives 409 (SR-04, change request [CR-03](../requirements/change-log.md)).
- `reassign` is a separate action and not a second `assign`. A supervisor who assigns a ticket that was assigned a moment ago still gets 409, so nobody takes a ticket away by accident (SR-07, SR-23). The new technician must start the work again, so the target is ASSIGNED.
- After reopen the ticket goes back to the **same technician** (SR-11), which is why the target is ASSIGNED and not NEW. The last resolution note stays visible until the next one replaces it; the history keeps all notes.
- The diagram matches the [transition table](../requirements/requirements.md#status-transition-table) one to one (the note at ASSIGNED is the reassign row), and each transition has unit tests in `TicketAssignmentTest`, `TicketReassignTest`, `TicketWorkflowTest` and `TicketReopenCloseTest`.

---

## 4. Sequence diagram: assign a ticket (normal and limit-reached paths)

![Sequence diagram: assign a ticket](diagrams/sequence-assign.png)

Source: [sequence-assign.mmd](diagrams/sequence-assign.mmd)

The other rejections (status not NEW, no priority, target not a technician) follow the same 409 path, and a missing `technicianId` gives 400; see the [decision table](../requirements/srs.md#43-decision-table-assign-ticket). The rejected paths leave the ticket unchanged because `Ticket` throws before changing any field and the service transaction rolls back. This is checked by `TicketAssignmentTest` and `TicketApiIntegrationTest.rejectsSixthOpenTicketForTechnicianWithConflict`.

**The role is checked before the technician is loaded.** Otherwise a requester or technician could find out which user ids exist (defect [D-05](../defects/defect-log.md)). `Ticket.assign` checks the role again, so the rule also holds without the service.

**Two assignments at the same time.** The count is only correct if no other assignment to this technician is still open. The second request therefore waits for the lock, counts again after the first one is committed and takes the "limit reached" path. Without the lock both requests were accepted (defect [D-02](../defects/defect-log.md)). `ParallelAssignmentTest` checks this path.

**Another technician.** `reassign` follows the same path with the same lock and the same limit (`ParallelAssignmentTest.reassignmentIsRejectedWhileLastFreePlaceIsTaken`).

**The same ticket twice at the same time.** If two supervisors give one ticket to two technicians, the lock does not help, because it is not the same technician. Here `version` protects the ticket: the second request gets 409 "the ticket was changed by someone else, reload and try again" (`concurrentChange` in `ApiExceptionHandler`), checked by `ParallelAssignmentTest.sameTicketIsAssignedOnlyOnce`.

---

## 5. Sequence diagram: report a problem (normal and invalid-input paths)

![Sequence diagram: report a problem](diagrams/sequence-report.png)

Source: [sequence-report.mmd](diagrams/sequence-report.mmd)

No ticket is stored on any rejected path (checked by `onlyRequesterAccountsCanCreateTickets`, `rejectsInvalidTicketWithBadRequest`, `rejectsUnknownCategoryWithClearMessage` and `rejectsMalformedJsonWithClearMessage`).

---

## 6. Relation to requirements

| Diagram | Requirements it explains |
| --- | --- |
| Use case | UR-01 … UR-07, SR-17 |
| Class | SR-01 … SR-16, SR-18, SR-19, SR-23, NFR-04 (no password in the domain), SR-07 (`version`) |
| State | SR-01, SR-03 … SR-06, SR-08 … SR-12, SR-15, SR-19, SR-23, transition table |
| Sequence: assign | SR-05, SR-06, SR-07 (lock and `version`), SR-17, SR-18, defects D-02 and D-05 |
| Sequence: report | UR-01, SR-01, SR-02, SR-03, SR-17, defect D-01 |

---

## 7. Known gaps and limitations

G-1 to G-4 were found while checking the models against the running application on 2026-12-22, G-5 and G-6 around the review of PR #5 on 2026-12-25. The client decided G-2 to G-6 in [session 02](../requirements/elicitation/interview-02.md) on 2026-12-28.

| # | Observed behavior | Requirement | Status / next step |
| --- | --- | --- | --- |
| G-1 | 20 parallel assignments of different tickets to one technician: 6 were accepted instead of 5. `@Version` protects one ticket, not the technician's count; both transactions read the count before either commits. | SR-07, SR-06 | **Closed** on 2026-12-27: defect D-02, the technician row is locked while counting |
| G-2 | A technician with 5 open tickets gets a 6th when a requester reopens a RESOLVED ticket, because `reopen` does not check the limit. | SR-06 and SR-11 do not say what should happen | **Closed** on 2026-12-28: this is what the client wants (CR-05), now stated in SR-06 and tested |
| G-3 | Technicians and supervisors could also create tickets; `Ticket.create` did not check the role. | UR-01, OQ-02 | **Closed** on 2026-12-28: only requester accounts create tickets (CR-04) |
| G-4 | A supervisor could change the priority of a CLOSED ticket. | SR-04 set no limit; SR-12 only forbids status changes | **Closed** on 2026-12-28: the priority is locked (CR-03) |
| G-5 | A ticket that is set to HIGH more than 4 hours after its creation is overdue at once. | SR-14 counts from the creation time | **Closed** on 2026-12-28: this is what the client wants, no change |
| G-6 | A ticket that is assigned after its deadline is no longer overdue, so late answers are not visible. | SR-15 counts only NEW tickets | **Accepted limitation**: the client does not need it in this release |

---

## Model history

| Version | Date | Change | Reason |
| --- | --- | --- | --- |
| 0.1 | 2026-12-22 | First version of all five diagrams | Drawn after TDD cycles 1–5 and the REST API (PR #1, PR #2), so they describe the existing code plus the planned SR-13 and SR-16 classes |
| 0.2 | 2026-12-27 | All diagrams use classic black and white UML notation. Use case: history is open to everyone who may see the ticket. Class: `StatusChange`, `DashboardSummary`, deadline, overdue and visibility methods are real code. Class: relations of `StatusChange` added. Sequence "assign": the technician row is locked before counting. Sequence "report": broken JSON is rejected before `create` is called. Gap G-1 closed, G-5 and G-6 added | PR #3 (SR-13), PR #4 and #7 (SR-18), PR #5 (SR-14, SR-15), PR #6 (SR-16), PR #9 (D-02) and the read API |
| 0.3 | 2026-12-28 | Class: `isEscalated`, `escalated` and `escalationTime` added. State: escalation at NEW and the locked priority at CLOSED added. Gaps G-2, G-4 and G-5 closed, G-3 deferred, G-6 accepted | Client session 02 (CR-02, CR-03, CR-05) |
| 0.4 | 2026-12-28 | Sequence "assign": the role is checked before the technician is loaded. Sequence "report": a user who is not a requester gets 403. Class: `escalatedTicketIds` added. Gap G-3 closed | Defects D-04 and D-05, CR-04, CR-02 |
| 0.5 | 2026-12-28 | Class: `reassign` added. State: reassign from ASSIGNED and IN_PROGRESS to ASSIGNED added | CR-07 |
| 0.6 | 2026-12-31 | Class: `getHistoryFor` added | CR-08 |

Later changes to the models are added here together with the pull request that caused them.
