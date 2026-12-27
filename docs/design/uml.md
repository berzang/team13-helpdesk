# UML Models

| | |
| --- | --- |
| Version | 0.2 |
| Date | 2026-12-27 |
| Based on | [Requirements register v1.1](../requirements/requirements.md), code after TDD cycle 15 (branch `KAN-17-read-api`) |

Diagrams are written in Mermaid so they are versioned with the code and rendered by GitHub. Everything shown in version 0.2 is implemented. How the models changed is listed in the [Model history](#model-history).

---

## 1. Use case diagram

Mermaid has no native use case notation; actors are shown as rounded nodes outside the system boundary and use cases as stadium nodes inside it.

```mermaid
flowchart LR
    R([Requester])
    T([Technician])
    S([Supervisor])

    subgraph HD[IT Help Desk system]
        UC1([Report problem])
        UC2([View tickets])
        UC3([Set priority])
        UC4([Assign ticket])
        UC5([Start work])
        UC6([Resolve with note])
        UC7([Reopen ticket])
        UC8([Close ticket])
        UC9([View dashboard])
        UC10([View ticket history])
        UC0([Log in])
    end

    R --- UC1
    R --- UC2
    R --- UC7
    R --- UC8
    R --- UC10
    T --- UC2
    T --- UC5
    T --- UC6
    T --- UC10
    S --- UC2
    S --- UC3
    S --- UC4
    S --- UC8
    S --- UC9
    S --- UC10

    UC1 -. include .-> UC0
    UC3 -. include .-> UC0
    UC5 -. include .-> UC0
```

Every use case includes *Log in* (SR-17); only three include arrows are drawn to keep the diagram readable.

| Use case | Actor | Requirements |
| --- | --- | --- |
| Report problem | Requester (the other roles are not blocked yet, gap [G-3](#7-known-gaps-and-limitations)) | UR-01, SR-01, SR-02, SR-03 |
| View tickets | Requester (own tickets), Technician, Supervisor | UR-01, UR-05, SR-14, SR-15, SR-18 |
| Set priority | Supervisor | UR-02, SR-04 |
| Assign ticket | Supervisor | UR-02, SR-05, SR-06, SR-07 |
| Start work, Resolve with note | Technician (assigned) | UR-03, SR-09, SR-10 |
| Reopen ticket | Requester (own ticket) | UR-04, SR-11 |
| Close ticket | Requester (own ticket), Supervisor | UR-04, SR-12 |
| View dashboard | Supervisor | UR-05, UR-06, SR-14, SR-15, SR-16 |
| View ticket history | Everyone who may see the ticket (assumption: SR-13 does not say who may read it) | UR-07, SR-13, SR-18 |

The diagram shows **who may start** a use case. It does not define the full authorization policy; the exact rules (for example "only the assigned technician", "only the own requester") are in the system requirements and the transition table.

---

## 2. Class diagram (core domain)

Only domain and persistence classes that carry project decisions are shown, and of the simple getters only `getHistory`; Spring framework classes are left out.

```mermaid
classDiagram
    direction LR

    class Ticket {
        +int MAX_OPEN_TICKETS_PER_TECHNICIAN = 5$
        +int MAX_REOPENS = 2$
        -Long id
        -long version
        -long requesterId
        -String title
        -String description
        -Category category
        -String location
        -Instant createdAt
        -TicketStatus status
        -Priority priority
        -Long technicianId
        -Instant assignedAt
        -String resolutionNote
        -Instant resolvedAt
        -int reopenCount
        +create(Actor requester, String title, String description, Category, String location, Instant)$ Ticket
        +setPriority(Actor, Priority)
        +assign(Actor, Actor technician, int openTickets, Instant)
        +start(Actor, Instant)
        +resolve(Actor, String note, Instant)
        +reopen(Actor, Instant)
        +close(Actor, Instant)
        +getResponseDeadline() Instant
        +isOverdue(Instant now) boolean
        +isVisibleTo(Actor) boolean
        +getHistory() List~StatusChange~
    }

    class StatusChange {
        <<record>>
        TicketStatus from
        TicketStatus to
        long actorId
        Instant at
        String note
    }

    class DashboardSummary {
        <<record>>
        long open
        long unassigned
        long overdue
        Map~Long,Long~ openPerTechnician
        +of(List~Ticket~, Instant)$ DashboardSummary
    }

    class Actor {
        <<record>>
        long id
        Role role
    }

    class UserAccount {
        -Long id
        -String name
        -String email
        -String passwordHash
        -Role role
        +toActor() Actor
    }

    class TicketStatus {
        <<enumeration>>
        NEW
        ASSIGNED
        IN_PROGRESS
        RESOLVED
        CLOSED
    }
    class Priority {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
        -Duration responseTime
    }
    class Category {
        <<enumeration>>
        HARDWARE
        SOFTWARE
        NETWORK
        ACCOUNT
    }
    class Role {
        <<enumeration>>
        REQUESTER
        TECHNICIAN
        SUPERVISOR
    }

    UserAccount "1" <-- "0..*" Ticket : requested by
    UserAccount "0..1" <-- "0..*" Ticket : assigned technician
    Ticket "1" *-- "0..*" StatusChange : history
    UserAccount "1" <-- "0..*" StatusChange : changed by
    StatusChange --> "2" TicketStatus : from, to
    Ticket --> TicketStatus
    Ticket --> "0..1" Priority
    Ticket --> Category
    UserAccount --> Role
    Actor --> Role
    UserAccount ..> Actor : creates
    Ticket ..> Actor : checks permission
    DashboardSummary ..> Ticket : counts
```

**Decisions shown in the diagram**

- **Rules live in `Ticket`.** Every state-changing method checks *who* acts (`NotAllowedException` → 403) and *whether the rule allows it* (`TicketRuleException` → 409) before it changes any field. A rejected request therefore leaves the ticket unchanged (SR-04, SR-06, SR-08).
- **`Actor` instead of `UserAccount` in the domain.** The domain only needs id and role; it never sees email or password hash (NFR-04) and can be tested without a database.
- **References by id.** `Ticket` stores `requesterId` and `technicianId` instead of object references, and `StatusChange` stores `actorId`. The multiplicities above are the logical relationships; the code keeps the aggregate small and avoids loading users for every ticket.
- **Workload is passed in.** `assign` receives the technician's current open-ticket count from the service, so the domain stays free of queries and the 5-ticket boundary is unit-tested (SR-06).
- **Time is passed in.** Every status method takes `Instant now`; tests use fixed times and check the SR-14/SR-15 deadline boundaries exactly.
- **The deadline is calculated, not stored.** `getResponseDeadline` adds the response time of the priority (4, 24 or 72 hours) to the creation time. A new priority therefore changes the deadline at once and no second value can become wrong.
- **The history belongs to the ticket.** `StatusChange` has no identity of its own (composition). One private method changes the status and adds the entry, so no status change can miss the history (SR-13).
- **Visibility is a rule of the ticket.** `isVisibleTo` decides who may see it (SR-18); the service turns "not visible" into 404.
- **`version`** is the optimistic-locking field. It protects one ticket against two changes at the same time; the limit of a technician needs the lock shown in [§4](#4-sequence-diagram-assign-a-ticket-normal-and-limit-reached-paths) (SR-07).

---

## 3. State diagram: Ticket

```mermaid
stateDiagram-v2
    [*] --> NEW : create [all fields valid] (SR-01, SR-03)
    NEW --> ASSIGNED : assign [supervisor, priority set, technician open < 5] (SR-05, SR-06)
    ASSIGNED --> IN_PROGRESS : start [assigned technician] (SR-09)
    IN_PROGRESS --> RESOLVED : resolve [assigned technician, note 1-1000 chars] (SR-09, SR-10)
    RESOLVED --> ASSIGNED : reopen [own requester, reopenCount < 2] / reopenCount++ (SR-11)
    RESOLVED --> CLOSED : close [own requester or supervisor] (SR-12)
    CLOSED --> [*]

    note right of NEW
        setPriority [supervisor] never changes the state (SR-04).
        Overdue if still NEW after the deadline (SR-15).
    end note
```

- Any event not drawn from a state is rejected with 409 and the ticket keeps its state (SR-08). Example: `close` in ASSIGNED.
- If the state fits but the **actor** is wrong, the request is rejected with 403 (for example another technician calls `start`). Another requester gets 404 for every action, because the ticket is hidden from them (SR-18). `start`, `resolve`, `reopen` and `close` check the state first; `assign` checks the role first.
- A missing or too long resolution note is invalid input: 400, and the ticket stays IN_PROGRESS (SR-10).
- `setPriority` is not a transition. The code currently accepts it in every state, including CLOSED (see [§7](#7-known-gaps-and-limitations)).
- After reopen the ticket goes back to the **same technician** (SR-11), which is why the target is ASSIGNED and not NEW. The last resolution note stays visible until the next one replaces it; the history keeps all notes.
- The diagram matches the [transition table](../requirements/requirements.md#status-transition-table) one to one, and each transition has unit tests in `TicketAssignmentTest`, `TicketWorkflowTest` and `TicketReopenCloseTest`.

---

## 4. Sequence diagram: assign a ticket (normal and limit-reached paths)

```mermaid
sequenceDiagram
    actor S as Supervisor
    participant C as TicketController
    participant Sv as TicketService
    participant TR as TicketRepository
    participant UR as UserAccountRepository
    participant T as Ticket
    participant H as ApiExceptionHandler

    S->>C: POST /api/tickets/{id}/assign {technicianId}
    Note over C: Spring Security has already checked the login (SR-17)
    C->>Sv: assign(id, actor, technicianId)
    Sv->>TR: findById(id)
    TR-->>Sv: ticket (404 if missing or not visible to the actor)
    Sv->>UR: findWithLockById(technicianId)
    Note over Sv,UR: Locks the technician row until the transaction ends.<br/>A parallel assignment to the same technician waits here (SR-07)
    UR-->>Sv: userAccount.toActor() (404 if missing)
    Sv->>TR: countByTechnicianIdAndStatusIn(technicianId, {ASSIGNED, IN_PROGRESS})
    TR-->>Sv: openTickets
    Sv->>T: assign(actor, technician, openTickets, now)

    alt actor is not a supervisor (SR-05)
        T--xSv: NotAllowedException
        Sv--xC: exception, transaction rolls back
        C->>H: notAllowed(e)
        H-->>S: 403 Forbidden {detail}
    else supervisor, status NEW, priority set, technician, openTickets < 5
        T-->>Sv: status = ASSIGNED, assignedAt = now
        Sv-->>C: ticket (transaction commits, version + 1, lock released)
        C-->>S: 200 OK {status: ASSIGNED}
    else openTickets >= 5 (SR-06)
        T--xSv: TicketRuleException("technician already has 5 open tickets")
        Sv--xC: exception, transaction rolls back
        C->>H: ruleViolation(e)
        H-->>S: 409 Conflict {detail}
    end
```

The other rejections (status not NEW, no priority, target not a technician) follow the same 409 path; see the [decision table](../requirements/srs.md#43-decision-table-assign-ticket). The rejected paths leave the ticket unchanged because `Ticket` throws before changing any field and the service transaction rolls back. This is checked by `TicketAssignmentTest` and `TicketApiIntegrationTest.rejectsSixthOpenTicketForTechnicianWithConflict`.

**Two assignments at the same time.** The count is only correct if no other assignment to this technician is still open. The second request therefore waits for the lock, counts again after the first one is committed and takes the "limit reached" path. Without the lock both requests were accepted (defect [D-02](../defects/defect-log.md)). `ParallelAssignmentTest` checks this path.

**The same ticket twice at the same time.** If two supervisors give one ticket to two technicians, the lock does not help, because it is not the same technician. Here `version` protects the ticket: the second request gets 409 "the ticket was changed by someone else, reload and try again" (`concurrentChange` in `ApiExceptionHandler`), checked by `ParallelAssignmentTest.sameTicketIsAssignedOnlyOnce`.

---

## 5. Sequence diagram: report a problem (normal and invalid-input paths)

```mermaid
sequenceDiagram
    actor R as Requester
    participant Sec as Spring Security
    participant C as TicketController
    participant Sv as TicketService
    participant T as Ticket
    participant TR as TicketRepository
    participant H as ApiExceptionHandler

    R->>Sec: POST /api/tickets {title, description, category, location}
    alt no valid session and no or wrong login
        Sec-->>R: 401 Unauthorized (SR-17)
    else logged in
        Sec->>C: request with the logged-in user
        Note over C: Spring reads the JSON body before create() is called
        alt category is not a known value (defect D-01) or the JSON is broken
            C->>H: HttpMessageNotReadableException
            H-->>R: 400 {detail}, e.g. "category must be one of: HARDWARE, SOFTWARE, NETWORK, ACCOUNT"
        else body readable
            Note over C: create(user, body)
            C->>Sv: create(actor, title, description, category, location)
            Sv->>T: Ticket.create(..., now)
            alt a field is missing or too long (SR-01)
                T--xSv: IllegalArgumentException, e.g. "title is required"
                Sv--xC: exception
                C->>H: invalidInput(e)
                H-->>R: 400 {detail}
            else valid
                T-->>Sv: new Ticket (status NEW, no priority)
                Sv->>TR: save(ticket)
                TR-->>Sv: ticket with id
                Sv-->>C: ticket
                C-->>R: 201 Created {id, status: NEW}
            end
        end
    end
```

No ticket is stored on any rejected path (checked by `rejectsInvalidTicketWithBadRequest`, `rejectsUnknownCategoryWithClearMessage` and `rejectsMalformedJsonWithClearMessage`).

---

## 6. Relation to requirements

| Diagram | Requirements it explains |
| --- | --- |
| Use case | UR-01 … UR-07, SR-17 |
| Class | SR-01 … SR-16, SR-18, NFR-04 (no password in the domain), SR-07 (`version`) |
| State | SR-01, SR-03 … SR-06, SR-08 … SR-12, SR-15, transition table |
| Sequence: assign | SR-05, SR-06, SR-07 (lock and `version`), SR-17, SR-18, defect D-02 |
| Sequence: report | SR-01, SR-02, SR-03, SR-17, defect D-01 |

---

## 7. Known gaps and limitations

G-1 to G-4 were found while checking the models against the running application on 2026-12-22, G-5 and G-6 around the review of PR #5 on 2026-12-25. The open gaps are questions for the next client session.

| # | Observed behavior | Requirement | Status / next step |
| --- | --- | --- | --- |
| G-1 | 20 parallel assignments of different tickets to one technician: 6 were accepted instead of 5. `@Version` protects one ticket, not the technician's count; both transactions read the count before either commits. | SR-07, SR-06 | **Closed** on 2026-12-27: defect D-02, the technician row is locked while counting |
| G-2 | A technician with 5 open tickets gets a 6th when a requester reopens a RESOLVED ticket, because `reopen` does not check the limit. | SR-06 and SR-11 do not say what should happen | Ask the client; then change the requirement or the code |
| G-3 | Technicians and supervisors can also create tickets; `Ticket.create` does not check the role. | UR-01, OQ-02 (who may create a ticket is still open) | Ask the client |
| G-4 | A supervisor can change the priority of a CLOSED ticket. | SR-04 sets no limit; SR-12 only forbids status changes | Ask the client |
| G-5 | A ticket that is set to HIGH more than 4 hours after its creation is overdue at once. | SR-14 counts from the creation time | Ask the client |
| G-6 | A ticket that is assigned after its deadline is no longer overdue, so late answers are not visible. | SR-15 counts only NEW tickets | Ask the client |

---

## Model history

| Version | Date | Change | Reason |
| --- | --- | --- | --- |
| 0.1 | 2026-12-22 | First version of all five diagrams | Drawn after TDD cycles 1–5 and the REST API (PR #1, PR #2), so they describe the existing code plus the planned SR-13 and SR-16 classes |
| 0.2 | 2026-12-27 | Use case: history is open to everyone who may see the ticket. Class: `StatusChange`, `DashboardSummary`, deadline, overdue and visibility methods are real code. Class: relations of `StatusChange` added. Sequence "assign": the technician row is locked before counting. Sequence "report": broken JSON is rejected before `create` is called. Gap G-1 closed, G-5 and G-6 added | PR #3 (SR-13), PR #4 and #7 (SR-18), PR #5 (SR-14, SR-15), PR #6 (SR-16), PR #9 (D-02) and the read API |

Later changes to the models are added here together with the pull request that caused them.
