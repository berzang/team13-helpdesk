# IT Help Desk

Team 13 – Software Engineering semester project 2026.

Students and staff report IT problems as tickets. A supervisor sets the priority and assigns each ticket to a technician. The technician resolves it, and the requester closes or reopens it. The product is a web application with a REST API and a database.

## Quick start with Docker

You need Git, access to this private repository and Docker with Compose (for example Docker Desktop). Java is not needed.

**Windows:** Docker Desktop needs WSL. If it is missing, run `wsl --install --no-distribution` and restart the computer. Use Git Bash for all commands on this page, because `curl` works differently in PowerShell.

```bash
git clone https://github.com/berzang/team13-helpdesk.git
cd team13-helpdesk
cp .env.example .env
docker compose up --detach --build
```

The first start takes a few minutes because the images are downloaded. Then open <http://localhost:8080/actuator/health>. The system is ready when it shows `"status":"UP"`.

Check the installation:

```bash
./scripts/smoke-test.sh
```

With another port or demo password: `DEMO_PASSWORD=secret ./scripts/smoke-test.sh http://localhost:8090`.

To run a published version without building it, see [install a release](docs/process/release.md#install-a-release).

| Task | Command |
| --- | --- |
| Show logs | `docker compose logs app` |
| Change to another version or go back | `scripts/change-version.sh v0.9.0`, see [release and rollback](docs/process/release.md) |
| Stop, keep the data | `docker compose down` |
| Stop and delete all data | `docker compose down --volumes` |

### Settings

The file `.env` contains the settings. It is not committed.

| Name | Meaning | Example |
| --- | --- | --- |
| `DB_PASSWORD` | Password of the database, set it before the first start | `change-me` |
| `DEMO_PASSWORD` | Password of the demo users, used when the database is empty | `demo1234` |
| `APP_PORT` | Port on your computer | `8080` |
| `APP_VERSION` | Version shown at `/actuator/info` | `dev` |

### Common problems

| Problem | Solution |
| --- | --- |
| `copy .env.example to .env first` | Run `cp .env.example .env` |
| `port is already allocated` or `ports are not available` | Set another `APP_PORT` in `.env` and start again |
| `password authentication failed` in the logs | `DB_PASSWORD` was changed after the first start. Use the old one, or delete the data with `docker compose down --volumes` |

## First steps

All data is synthetic. The password of the demo users is `demo1234`.

| User | Role |
| --- | --- |
| `student@helpdesk.test`, `staff@helpdesk.test` | Requester |
| `supervisor@helpdesk.test` | Supervisor |
| `tech1@helpdesk.test`, `tech2@helpdesk.test` | Technician |

Open <http://localhost:8080> and log in with one of these users.

1. As `student@helpdesk.test`, fill in **Report a problem** and press **Send report**.
2. As `supervisor@helpdesk.test`, open the ticket, save a **priority** and **assign** it to a technician.
3. As `tech1@helpdesk.test`, press **Start work**, then describe the solution and press **Mark as resolved**.
4. As `student@helpdesk.test`, open the ticket again and confirm the solution, or open it again.

### Use the API

Report a problem as a student:

```bash
curl -u student@helpdesk.test:demo1234 -H "Content-Type: application/json" \
  -d '{"title": "Projector broken", "description": "Does not turn on", "category": "HARDWARE", "location": "B204"}' \
  http://localhost:8080/api/tickets
```

Set the priority as a supervisor. Replace `1` with the `id` from the answer:

```bash
curl -u supervisor@helpdesk.test:demo1234 -X PUT -H "Content-Type: application/json" \
  -d '{"priority": "HIGH"}' http://localhost:8080/api/tickets/1/priority
```

Show the dashboard:

```bash
curl -u supervisor@helpdesk.test:demo1234 http://localhost:8080/api/dashboard
```

All endpoints are listed in the [SRS](docs/requirements/srs.md#51-rest-api).

## Development

You need Java 21 and, for the tests, Chrome. The application then uses a database in memory, so all data is lost when it stops.

```bash
./mvnw spring-boot:run
```

```bash
./mvnw verify
```

`verify` runs all tests and writes the coverage report to `target/site/jacoco/index.html`. On Windows use `mvnw.cmd`. The first run downloads the Chrome driver.

## Documentation

| Topic | Document |
| --- | --- |
| Overview | [final report](docs/final-report.md), [evidence index](docs/evidence-index.md) |
| Requirements | [SRS](docs/requirements/srs.md), [requirements register](docs/requirements/requirements.md) |
| Design | [UML models](docs/design/uml.md), [architecture](docs/design/architecture.md) |
| Tests | [TDD cycles](docs/tdd/README.md), [fault injection](docs/testing/fault-injection.md), [browser test](docs/testing/browser-test.md) |
| Changes and client sessions | [change log](docs/requirements/change-log.md), [session 01](docs/requirements/elicitation/interview-01.md), [session 02](docs/requirements/elicitation/interview-02.md) |
| Usability | [usability test](docs/testing/usability-test.md) |
| Setup | [independent setup attempt](docs/testing/setup-attempt.md) |
| Defects | [defect log](docs/defects/defect-log.md) |
| Performance | [performance test](docs/testing/performance-test.md) |
| Release | [release and rollback](docs/process/release.md) |
| Process | [Kanban process and metrics](docs/process/kanban.md), [CI failure analysis](docs/process/ci-failure-analysis.md), [risk register](docs/process/risk-register.md), [contributions](docs/process/contributions.md), [tools and dependencies](docs/process/tools-and-dependencies.md) |
| AI use | [AI usage log](docs/process/ai-usage-log.md) |
| Demo | [demo and defense](docs/process/demo-and-defense.md) |
