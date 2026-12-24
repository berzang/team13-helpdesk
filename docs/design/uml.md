# UML Models

| | |
| --- | --- |
| Version | 0.1 |
| Date | 2026-12-22 |
| Based on | [Requirements register v1.1](../requirements/requirements.md), code on branch `api-ticket-endpoints` |

Diagrams are written in Mermaid so they are versioned with the code and rendered by GitHub. Elements marked **planned** belong to requirements that are not implemented yet; they are updated when the matching pull request is merged (see [Model history](#model-history)).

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
        UC9([View dashboard - planned])
        UC10([View ticket history - planned])
        UC0([Log in])
    end

    R --- UC1
    R --- UC2
    R --- UC7
    R --- UC8
    T --- UC2
    T --- UC5
    T --- UC6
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
| Report problem | Requester | UR-01, SR-01, SR-02, SR-03 |
| View tickets | All roles | UR-01, SR-18 (planned: requester sees only own tickets) |
| Set priority | Supervisor | UR-02, SR-04 |
| Assign ticket | Supervisor | UR-02, SR-05, SR-06, SR-07 |
| Start work, Resolve with note | Technician (assigned) | UR-03, SR-09, SR-10 |
| Reopen ticket | Requester (own ticket) | UR-04, SR-11 |
| Close ticket | Requester (own ticket), Supervisor | UR-04, SR-12 |
| View dashboard | Supervisor | UR-05, UR-06, SR-14, SR-15, SR-16 |
| View ticket history | Supervisor (assumption: SR-13 does not say who may read it) | UR-07, SR-13 |

The diagram shows **who may start** a use case. It does not define the full authorization policy; the exact rules (for example "only the assigned technician", "only the own requester") are in the system requirements and the transition table.

---

## 2. Class diagram (core domain)

Only domain and persistence classes that carry project decisions are shown; Spring framework classes are left out.

```mermaid
classDiagram
    direction LR

    class Ticket {
        +MAX_OPEN_TICKETS_PER_TECHNICIAN = 5
        +MAX_REOPENS = 2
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
        +create(Actor, title, description, Category, location, Instant)$ Ticket
        +setPriority(Actor, Priority)
        +assign(Actor, Actor technician, int openTickets, Instant)
        +start(Actor, Instant)
        +resolve(Actor, String note, Instant)
        +reopen(Actor, Instant)
        +close(Actor, Instant)
    }

    class StatusChange {
        <<record, planned SR-13>>
        TicketStatus from
        TicketStatus to
        long actorId
        Instant at
        String note
    }

    class DashboardSummary {
        <<record, planned SR-16>>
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
- **References by id.** `Ticket` stores `requesterId` and `technicianId` instead of object references. The multiplicities above are the logical relationships; the code keeps the aggregate small and avoids loading users for every ticket.
- **Workload is passed in.** `assign` receives the technician's current open-ticket count from the service, so the domain stays free of queries and the 5-ticket boundary is unit-tested (SR-06).
- **Time is passed in.** Every status method takes `Instant now`; tests use fixed times and SR-14/SR-15 deadline boundaries can be tested exactly.
- **`version`** is the optimistic-locking field used for SR-07.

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
        Overdue if still NEW after the deadline (SR-15, planned).
    end note
```

- Any event not drawn from a state is rejected with 409 and the ticket keeps its state (SR-08). Example: `close` in ASSIGNED.
- If the state fits but the **actor** is wrong, the request is rejected with 403 (for example another technician calls `start`). `start`, `resolve`, `reopen` and `close` check the state first; `assign` checks the role first.
- `setPriority` is not a transition. The code currently accepts it in every state, including CLOSED (see [§7](#7-known-gaps-and-limitations)).
- After reopen the ticket goes back to the **same technician** (SR-11), which is why the target is ASSIGNED and not NEW.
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

    S->>C: POST /api/tickets/{id}/assign {technicianId} (HTTP Basic)
    Note over C: Spring Security has already checked the login (SR-17)
    C->>Sv: assign(id, actor, technicianId)
    Sv->>TR: findById(id)
    TR-->>Sv: ticket
    Sv->>UR: findById(technicianId)
    UR-->>Sv: userAccount.toActor()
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
        Sv-->>C: ticket (transaction commits, version + 1)
        C-->>S: 200 OK {status: ASSIGNED}
    else openTickets >= 5 (SR-06)
        T--xSv: TicketRuleException("technician already has 5 open tickets")
        Sv--xC: exception, transaction rolls back
        C->>H: ruleViolation(e)
        H-->>S: 409 Conflict {detail}
    end
```

The other rejections (status not NEW, no priority, target not a technician) follow the same 409 path; see the [decision table](../requirements/srs.md#43-decision-table-assign-ticket). The rejected paths leave the ticket unchanged because `Ticket` throws before changing any field and the service transaction rolls back. This is checked by `TicketAssignmentTest` and `TicketApiIntegrationTest.rejectsSixthOpenTicketForTechnicianWithConflict`.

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
    alt no or wrong login
        Sec-->>R: 401 Unauthorized (SR-17)
    else logged in
        Sec->>C: create(user, body)
        alt category is not a known value (defect D-01)
            C->>H: HttpMessageNotReadableException
            H-->>R: 400 "category must be one of: HARDWARE, SOFTWARE, NETWORK, ACCOUNT"
        else body readable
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

No ticket is stored on any rejected path (checked by `rejectsInvalidTicketWithBadRequest` and `rejectsUnknownCategoryWithClearMessage`).

---

## 6. Relation to requirements

| Diagram | Requirements it explains |
| --- | --- |
| Use case | UR-01 … UR-07, SR-17 |
| Class | SR-01 … SR-16, NFR-04 (no password in the domain), SR-07 (`version`) |
| State | SR-03, SR-05, SR-06, SR-08 … SR-12, transition table |
| Sequence: assign | SR-05, SR-06, SR-17, SR-07 (transaction) |
| Sequence: report | SR-01, SR-02, SR-03, SR-17, defect D-01 |

---

## 7. Known gaps and limitations

Found while checking the models against the running application on 2026-12-22. They are not fixed yet.

| # | Observed behavior | Requirement | Next step |
| --- | --- | --- | --- |
| G-1 | 20 parallel assignments of different tickets to one technician: 6 were accepted instead of 5. `@Version` protects one ticket, not the technician's count; both transactions read the count before either commits. | SR-07, SR-06 | Defect: concurrency test first, then lock the technician row while counting or keep a versioned workload counter |
| G-2 | A technician with 5 open tickets gets a 6th when a requester reopens a RESOLVED ticket, because `reopen` does not check the limit. | SR-06 and SR-11 do not say what should happen | Ask the client; then change the requirement or the code |
| G-3 | Technicians and supervisors can also create tickets; `Ticket.create` does not check the role. | UR-01, OQ-02 (who may create a ticket is still open) | Ask the client |
| G-4 | A supervisor can change the priority of a CLOSED ticket. | SR-04 sets no limit; SR-12 only forbids status changes | Ask the client |

---

## Model history

| Version | Date | Change | Reason |
| --- | --- | --- | --- |
| 0.1 | 2026-12-22 | First version of all five diagrams | Drawn after TDD cycles 1–5 and the REST API (PR #1, PR #2), so they describe the existing code plus the planned SR-13 and SR-16 classes |

Later changes to the models are added here together with the pull request that caused them.
