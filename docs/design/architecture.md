# Architecture

| | |
| --- | --- |
| Version | 0.6 |
| Date | 2026-12-30 |
| Models | [uml.md](uml.md) |

## 1. Overview

A single Spring Boot application with a REST API and a web page. The page and the tests talk to the same API.

![Architecture overview](diagrams/architecture.png)

Source: [architecture.mmd](diagrams/architecture.mmd)

## 2. Responsibilities and interfaces

| Part | Responsibility | Interface it offers | Depends on |
| --- | --- | --- | --- |
| `ticket/domain` | All rules about tickets: validation, permissions, state transitions, limits, history, deadline, escalation, visibility, dashboard counts | Public methods of `Ticket` (`create`, `setPriority`, `assign`, `reassign`, `start`, `resolve`, `reopen`, `close`, `isOverdue`, `isEscalated`, `isVisibleTo`), `DashboardSummary.of` | `user/domain`; no Spring, only JPA annotations |
| `user/domain` | Who is acting | `Actor(id, role)`, `Role` | – |
| `ticket/application` | One use case per method: load, call the rule, save, inside one transaction; supplies the current time and the technician's workload; hides tickets the user may not see; checks who may open the dashboard and the list of technicians; locks the technician during an assignment | `TicketService` | domain, persistence, `Clock` |
| `ticket/persistence`, `user/persistence` | Store and query tickets and users | `TicketRepository`, `UserAccountRepository` | domain, Spring Data JPA |
| `ticket/web` | HTTP mapping only: read JSON, call the service, return JSON | REST API `/api/tickets`, `/api/dashboard`, `/api/technicians` and `/api/rules` (see [SRS §5](../requirements/srs.md#5-external-interfaces)) | application, domain (returns `DashboardSummary` directly), `config` (logged-in user) |
| `user/web` | Who is logged in | `GET /api/me` | `config` (logged-in user) |
| `static` (page) | Show forms, lists and possible actions in the browser; contains no rules | `index.html`, `app.js`, `style.css` | REST API |
| `common/web` | Turn exceptions into HTTP status and a readable message | `ProblemDetail` JSON (`title`, `detail`, `status`) | exceptions of domain and application |
| `config` | Login, password hashing, clock, synthetic demo users | `SecurityFilterChain`, `UserDetailsService`, `Clock` | user persistence, Spring Security |

Error mapping: invalid input 400 · not logged in 401 · not allowed 403 · not found 404 · rule violated or concurrent change 409. The 401 response comes from Spring Security and has no body.

## 3. Decisions and trade-offs

| # | Decision | Alternatives considered | Why | Cost / trade-off |
| --- | --- | --- | --- | --- |
| AD-01 | **Rich domain model**: rules inside `Ticket`, not in the service or controller | Rules in `TicketService` (anemic model) | One place per rule; rules testable in milliseconds without Spring; TDD cycles stay small; the same rule holds for API and UI | `Ticket` grows with every rule; it needs a protected no-arg constructor and non-final fields for JPA |
| AD-02 | **Time and workload passed in as parameters** (`Instant now`, `int openTickets`) | Domain reads `Instant.now()` and queries the repository itself | Deterministic tests for deadline boundaries (SR-14, SR-15) and the 5-ticket limit (SR-06) | The service must remember to pass the correct values; a wrong count would break SR-06 silently, so it is covered by an integration test |
| AD-03 | **HTTP Basic login that starts a session of 30 minutes, CSRF protection off** (changed in 0.2, before: stateless) | Stateless HTTP Basic, JWT, form login | BCrypt is slow on purpose. When every request checked the password, the ticket list did not reach NFR-01 (trial with 50 users: p95 2286 ms, with session 56 ms) | The server keeps sessions in memory, so they are lost after a restart. A session cookie can be misused by other sites, so it is `HttpOnly` and `SameSite=Strict`. A failed login must not create a session (`LoginSessionTest`). HTTPS is required outside localhost |
| AD-04 | **Optimistic locking (`@Version`) for a ticket, row lock on the technician for an assignment** (changed in 0.2, before: only `@Version`) | Only `@Version`; a workload counter in the user row | `@Version` holds no lock while a user thinks. It cannot protect the 5-ticket limit, because two assignments change two different tickets (defect D-02). The row lock is held only for one short transaction | Assignments to the same technician run one after another; assignments to other technicians do not wait |
| AD-05 | **H2 in memory first, PostgreSQL in the test deployment** | PostgreSQL from day one | No installation for team members; fast tests | Database differences may show up late; mitigated by running all tests on H2 and on PostgreSQL in every CI run |
| AD-06 | **One deployable application** (modular monolith with feature packages) | Separate services | Small team, one database, simple CI and deployment | Packages must be kept apart by discipline, not by the build |
| AD-07 | **A hidden ticket gives 404, not 403** | 403 Forbidden | 403 would tell a requester that the ticket exists (SR-18, review of PR #7) | A user cannot see whether the id is wrong or the ticket belongs to someone else |
| AD-08 | **Paging in the database**, total in the `X-Total-Count` header | Return all tickets; a page object with metadata in the body | The response stays small with 1,000 tickets (NFR-01) and the body stays a simple list | The visibility rule for lists is also in the query (the filter `requesterId`), so a change of SR-18 has to be made in two places |
| AD-09 | **Web page with plain HTML, CSS and JavaScript**, served by the same application | React or Angular; pages created on the server | No second build and no additional libraries; page and API have the same address, so the session cookie with `SameSite=Strict` works | More own code for drawing the page. The main workflow is tested in Chrome ([browser test](../testing/browser-test.md)), other browsers only by hand |

## 4. Constraints

- Java 21, Spring Boot 4.2, Maven wrapper; must build with `./mvnw verify` on GitHub Actions.
- Only synthetic data; demo password comes from `DEMO_PASSWORD` (default `demo1234`).
- `/actuator/health` (deployment smoke test, NFR-03) and `/actuator/info` and the files of the web page are public; every other address needs a login (SR-17).

## 5. Test deployment

`compose.yaml` starts two containers: the application and PostgreSQL. The application starts after the database is ready and is reachable only from the same computer. The data is stored in a volume, so it survives a restart. Passwords come from the file `.env`, which is not committed. The image contains the Git revision (`APP_VERSION`), shown at `/actuator/info`. CI builds the image only after all tests have passed, starts both containers and runs `scripts/smoke-test.sh`.

A tag on `main` creates a release with the image and the JAR file. `scripts/change-version.sh` changes the running version and also goes back to an older one, see [release and rollback](../process/release.md).

## 6. Change history

| Version | Date | Change |
| --- | --- | --- |
| 0.1 | 2026-12-22 | First description after the REST API |
| 0.2 | 2026-12-27 | AD-03 (session after login) and AD-04 (lock on the technician) changed after measurement and defect D-02; AD-07, AD-08 and the dashboard added |
| 0.3 | 2026-12-28 | PostgreSQL and the test deployment with Docker Compose added (AD-05, section 5); escalation added to the domain rules (CR-02) |
| 0.4 | 2026-12-28 | Web page added (AD-09, CR-06) |
| 0.5 | 2026-12-30 | Release, update and rollback described in [release and rollback](../process/release.md) |
| 0.6 | 2026-12-30 | AD-09: automated browser test added |
