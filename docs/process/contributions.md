# Contributions

This page shows what each member did and where it can be checked. The number of commits is not a measure of performance, but it shows an imbalance that we do not hide: on 2026-12-31, 99 of 119 commits on `main` (without merge commits) come from Berzan Geçit.

| Member | Student number | GitHub |
| --- | --- | --- |
| Berzan Geçit | 210316014 | `berzang` |
| Moaaz Alhamoud | 210316077 | `Moaaz643` |
| Abdulatif Favaz | 210316088 | `aboodalfawaz6-netizen` |
| Ali Berkay Eren | 220316003 | `aliberkay17` |
| Mert Erten | 210316043 | `Loading3509` |

## Work and effect

| Member | Requirements | Code and tests | Review of others | Other |
| --- | --- | --- | --- | --- |
| Berzan Geçit | Interviewer in [session 01](../requirements/elicitation/interview-01.md) and [session 03](../requirements/elicitation/interview-03.md); requirements register, SRS, UML | Domain rules SR-01 to SR-12, REST API, web page with [browser test](../testing/browser-test.md), escalation, reassignment, defects D-01 to D-08 | [PR 4](https://github.com/berzang/team13-helpdesk/pull/4), [8](https://github.com/berzang/team13-helpdesk/pull/8), [12](https://github.com/berzang/team13-helpdesk/pull/12), [19](https://github.com/berzang/team13-helpdesk/pull/19), [20](https://github.com/berzang/team13-helpdesk/pull/20), [21](https://github.com/berzang/team13-helpdesk/pull/21), [27](https://github.com/berzang/team13-helpdesk/pull/27), [28](https://github.com/berzang/team13-helpdesk/pull/28) | CI, containers, release and rollback, process metrics |
| Moaaz Alhamoud | Client role-player in all three sessions; found defect D-08 and the open reason of a handover (CR-08); asked for the technician filter and the reason in the history (CR-07) | Status history SR-13 with 6 tests and the database test ([PR 3](https://github.com/berzang/team13-helpdesk/pull/3)) | [PR 1](https://github.com/berzang/team13-helpdesk/pull/1), [18](https://github.com/berzang/team13-helpdesk/pull/18), [26](https://github.com/berzang/team13-helpdesk/pull/26), [30](https://github.com/berzang/team13-helpdesk/pull/30) | [Risk register](risk-register.md) ([PR 20](https://github.com/berzang/team13-helpdesk/pull/20)); [demo plan and defense preparation](demo-and-defense.md) ([PR 28](https://github.com/berzang/team13-helpdesk/pull/28)) |
| Abdulatif Favaz | Note-taker in session 01 | Deadline and overdue rule SR-14 and SR-15 with 8 tests ([PR 5](https://github.com/berzang/team13-helpdesk/pull/5)); missing boundary and transition tests ([PR 8](https://github.com/berzang/team13-helpdesk/pull/8)) | [PR 2](https://github.com/berzang/team13-helpdesk/pull/2), [7](https://github.com/berzang/team13-helpdesk/pull/7), [9](https://github.com/berzang/team13-helpdesk/pull/9), [10](https://github.com/berzang/team13-helpdesk/pull/10), [11](https://github.com/berzang/team13-helpdesk/pull/11), [13](https://github.com/berzang/team13-helpdesk/pull/13), [14](https://github.com/berzang/team13-helpdesk/pull/14), [17](https://github.com/berzang/team13-helpdesk/pull/17), [25](https://github.com/berzang/team13-helpdesk/pull/25) | Coverage report in CI ([PR 12](https://github.com/berzang/team13-helpdesk/pull/12)); [independent setup attempt](../testing/setup-attempt.md) with corrections of the guides ([PR 27](https://github.com/berzang/team13-helpdesk/pull/27)) |
| Ali Berkay Eren | Interviewer in [session 02](../requirements/elicitation/interview-02.md) | Visibility rule SR-18 with 4 tests ([PR 4](https://github.com/berzang/team13-helpdesk/pull/4)); acceptance tests for SC-01 to SC-03 ([PR 19](https://github.com/berzang/team13-helpdesk/pull/19)) | [PR 3](https://github.com/berzang/team13-helpdesk/pull/3), [15](https://github.com/berzang/team13-helpdesk/pull/15) | – |
| Mert Erten | Present in session 01 | Dashboard numbers SR-16 with 6 tests ([PR 6](https://github.com/berzang/team13-helpdesk/pull/6)) | [PR 5](https://github.com/berzang/team13-helpdesk/pull/5), [16](https://github.com/berzang/team13-helpdesk/pull/16), [23](https://github.com/berzang/team13-helpdesk/pull/23), [29](https://github.com/berzang/team13-helpdesk/pull/29) | [Fault injection](../testing/fault-injection.md) that led to defect D-07 ([PR 21](https://github.com/berzang/team13-helpdesk/pull/21)) |

## Reviews that changed the product

| Review | Reviewer | Effect |
| --- | --- | --- |
| [PR 3](https://github.com/berzang/team13-helpdesk/pull/3) | Ali Berkay Eren | The database test also checks the previous status and the time |
| [PR 7](https://github.com/berzang/team13-helpdesk/pull/7) | Abdulatif Favaz | Actions on a ticket of another requester answer 404, so nobody learns that the ticket exists (TDD cycle 11) |
| [PR 17](https://github.com/berzang/team13-helpdesk/pull/17) | Abdulatif Favaz | The page shows the technician, and typed text is kept (defect D-06) |
| [PR 18](https://github.com/berzang/team13-helpdesk/pull/18) | Moaaz Alhamoud as the client | Filter by technician and a required reason (TDD cycles 24 and 25) |
| [PR 20](https://github.com/berzang/team13-helpdesk/pull/20) | Berzan Geçit | The risk of a release and a rollback that were never tried was added as R-03 |

The use of an AI assistant is recorded in the [AI usage log](ai-usage-log.md).
