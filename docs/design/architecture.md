# Architecture

| | |
| --- | --- |
| Version | 0.1 |
| Date | 2026-12-22 |
| Models | [uml.md](uml.md) |

## 1. Overview

A single Spring Boot application with a REST API. A browser UI (planned) and the tests talk to the same API.

```mermaid
flowchart TB
    Client[Browser UI - planned / API client / tests]
    subgraph App[Spring Boot application]
        Sec[Spring Security: HTTP Basic login]
        Web[ticket/web: TicketController, request and response records]
        Err[common/web: ApiExceptionHandler]
        App1[ticket/application: TicketService, transactions, clock]
        Dom[ticket/domain + user/domain: Ticket rules, Actor, enums]
        Per[ticket/persistence + user/persistence: Spring Data repositories]
        Health["Actuator: GET /actuator/health, public"]
    end
    DB[(H2 in memory now, PostgreSQL planned)]

    Client -->|HTTP + JSON| Sec --> Web --> App1 --> Dom
    App1 --> Per --> DB
    Web -. exceptions .-> Err
    Client --> Health
```

## 2. Responsibilities and interfaces

| Part | Responsibility | Interface it offers | Depends on |
| --- | --- | --- | --- |
| `ticket/domain` | All business rules: validation, permissions, state transitions, limits | Public methods of `Ticket` (`create`, `setPriority`, `assign`, `start`, `resolve`, `reopen`, `close`) | `user/domain`; no Spring, only JPA annotations |
| `user/domain` | Who is acting | `Actor(id, role)`, `Role` | – |
| `ticket/application` | One use case per method: load, call the rule, save, inside one transaction; supplies the current time and the technician's workload | `TicketService` | domain, persistence, `Clock` |
| `ticket/persistence`, `user/persistence` | Store and query tickets and users | `TicketRepository`, `UserAccountRepository` | domain, Spring Data JPA |
| `ticket/web` | HTTP mapping only: read JSON, call the service, return JSON | REST API `/api/tickets` (see [SRS §5](../requirements/srs.md#5-external-interfaces)) | application |
| `common/web` | Turn exceptions into HTTP status and a readable message | `ProblemDetail` JSON (`title`, `detail`, `status`) | exceptions of domain and application |
| `config` | Login, password hashing, clock, synthetic demo users | `SecurityFilterChain`, `UserDetailsService`, `Clock` | user persistence, Spring Security |

Error mapping: invalid input 400 · not logged in 401 · not allowed 403 · not found 404 · rule violated or concurrent change 409. The 401 response comes from Spring Security and has no body.

## 3. Decisions and trade-offs

| # | Decision | Alternatives considered | Why | Cost / trade-off |
| --- | --- | --- | --- | --- |
| AD-01 | **Rich domain model**: rules inside `Ticket`, not in the service or controller | Rules in `TicketService` (anemic model) | One place per rule; rules testable in milliseconds without Spring; TDD cycles stay small; the same rule holds for API and UI | `Ticket` grows with every rule; it needs a protected no-arg constructor and non-final fields for JPA |
| AD-02 | **Time and workload passed in as parameters** (`Instant now`, `int openTickets`) | Domain reads `Instant.now()` and queries the repository itself | Deterministic tests for deadline boundaries (SR-14, SR-15) and the 5-ticket limit (SR-06) | The service must remember to pass the correct values; a wrong count would break SR-06 silently, so it is covered by an integration test |
| AD-03 | **HTTP Basic, stateless, CSRF off** | Form login with sessions, JWT | Simplest secure option for an API and for MockMvc tests; passwords stored with BCrypt (NFR-04) | Credentials are sent with every request, so HTTPS is required outside localhost; to be reviewed when the browser UI is added |
| AD-04 | **Optimistic locking (`@Version`)** for concurrent changes | Pessimistic row locks | No locks held while a user thinks; conflicts are rare in a unit with one supervisor | Covers the same ticket only; parallel assignments of different tickets to the same technician can exceed the limit (gap G-1 in [uml.md §7](uml.md#7-known-gaps-and-limitations)) |
| AD-05 | **H2 in memory first, PostgreSQL in the test deployment** | PostgreSQL from day one | No installation for team members; fast tests | Database differences may show up late; mitigated by running the integration tests against PostgreSQL in Docker (planned) |
| AD-06 | **One deployable application** (modular monolith with feature packages) | Separate services | Small team, one database, simple CI and deployment | Packages must be kept apart by discipline, not by the build |

## 4. Constraints

- Java 21, Spring Boot 4.2, Maven wrapper; must build with `./mvnw verify` on GitHub Actions.
- Only synthetic data; demo password comes from `DEMO_PASSWORD` (default `demo1234`).
- Health endpoint public for the deployment smoke test (NFR-03); every other endpoint needs a login (SR-17).
