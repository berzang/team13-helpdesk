# Performance Test (NFR-01)

**Result: passed.** In four runs, 95 % of the requests were answered within 49 to 92 ms. The limit is 500 ms.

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

| | Run 1 | Run 2 | Run 3 | Run 4 |
| --- | --- | --- | --- | --- |
| Start | 2026-12-29 21:15 | 2026-12-29 21:16 | 2026-12-30 00:30 | 2026-12-30 00:31 |
| Requests | 82,725 | 131,262 | 110,666 | 120,991 |
| Requests per second | 1,379 | 2,188 | 1,844 | 2,017 |
| Wrong or failed answers | 0 | 0 | 0 | 0 |
| Median | 28 ms | 19 ms | 22 ms | 21 ms |
| **95th percentile** | **92 ms** | **49 ms** | **64 ms** | **54 ms** |
| 99th percentile | 141 ms | 78 ms | 105 ms | 85 ms |
| Maximum | 356 ms | 234 ms | 278 ms | 255 ms |

Runs 1 and 3 started with new containers, runs 2 and 4 followed directly after them. The second run of each pair was faster, probably because the Java virtual machine had already optimized the code. The values between the two days differ, because other programs also ran on the laptop.

After run 4 the application used 561 MB and the database 52 MB of memory. The log of the application contained no errors. The application was ready 8 and 6 seconds after its start (NFR-03 allows 60 seconds).

The dashboard has no requirement of its own. In runs 3 and 4 it was measured for information: 100 requests of one supervisor took 6 and 4 ms in the median.

## How to repeat it

```bash
docker compose up --detach --build
python3 scripts/load-test.py http://localhost:8080
```

Use this only with a test system, because the script creates 1,000 tickets. It creates the missing tickets, logs in each virtual user once, checks that every answer has status 200 and 20 tickets, and ends with an error when the limit is not met.

## Limits of this test

- The virtual users ran on the same computer as the server. A network would add time to every request.
- The containers were started one by one with Podman, because `docker compose` is not installed on this computer. The images and settings are the same as in `compose.yaml`. CI starts the system with `docker compose`.
- The dashboard loads all tickets. With many more than 1,000 tickets it would become slower.
- A short trial of 15 seconds on 2026-12-27, before the login used sessions, had a 95th percentile of 2,286 ms. The reason and the change are described in [architecture decision AD-03](../design/architecture.md#3-decisions-and-trade-offs).
