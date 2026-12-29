# Performance Test (NFR-01)

**Result: passed.** In two runs 95 % of the requests were answered within 92 ms and 49 ms. The limit is 500 ms.

| | |
| --- | --- |
| Requirement | [NFR-01](../requirements/requirements.md#non-functional-requirements): 95th percentile of `GET /api/tickets` (first page, 20 items) below 500 ms |
| Load | 1,000 tickets, 50 virtual users at the same time, 60 seconds, no pauses between the requests |
| Users | 10 virtual users for each of the 5 demo accounts, so all three roles are included |
| Tested version | Commit `c2235c4`, built with the `Dockerfile` of the project |
| Environment | Application (Java 21) and PostgreSQL 17 in two containers on a laptop |
| Computer | Intel Core i5-10200H, 8 threads, 15 GiB memory, SSD, Fedora Linux 44, Podman 5.8.9 |
| Tool | `scripts/load-test.py`, Python 3.14 |

## Results

| | Run 1, 2026-12-29 21:15 | Run 2, 2026-12-29 21:16 |
| --- | --- | --- |
| Requests | 82,725 (1,379 per second) | 131,262 (2,188 per second) |
| Wrong or failed answers | 0 | 0 |
| Median | 28 ms | 19 ms |
| **95th percentile** | **92 ms** | **49 ms** |
| 99th percentile | 141 ms | 78 ms |
| Maximum | 356 ms | 234 ms |

The second run was faster because the Java virtual machine had already optimized the code. The application used 604 MB and the database 53 MB of memory after the second run. The log of the application contained no errors.

The application was ready 8 seconds after its start (NFR-03 allows 60 seconds).

## How to repeat it

```bash
docker compose up --detach --build
python3 scripts/load-test.py http://localhost:8080
```

The script creates the missing tickets, logs in each virtual user once, checks that every answer has status 200 and 20 tickets, and ends with an error when the limit is not met.

## Limits of this test

- The virtual users ran on the same computer as the server. A network would add time to every request.
- The containers were started one by one with Podman, because `docker compose` is not installed on this computer. The images and settings are the same as in `compose.yaml`. CI starts the system with `docker compose`.
- Only the ticket list was measured, because the requirement names only the list. The dashboard loads all tickets and would become slower with many more tickets.
- One earlier trial on 2026-12-27 without sessions failed with 2,286 ms. The reason and the change are described in [architecture decision AD-03](../design/architecture.md#3-decisions-and-trade-offs).
