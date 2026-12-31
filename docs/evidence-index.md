# Evidence Index

| | |
| --- | --- |
| Project | Team 13, Topic 4: IT Help Desk and Service Request Workflow |
| Method | Kanban |
| Release for the assessment | [`v1.0.1`](https://github.com/berzang/team13-helpdesk/releases/tag/v1.0.1), commit `1fff13e`. Only documents are newer on `main` |
| Earlier releases | `v1.0.0`, commit `98ba80a`; `v0.9.0` (release candidate), commit `daea3fc` |
| Main report | [Final report](final-report.md) |

## Where to find the evidence

| Topic of the course guide | Evidence |
| --- | --- |
| Repository | [berzang/team13-helpdesk](https://github.com/berzang/team13-helpdesk), [pull requests](https://github.com/berzang/team13-helpdesk/pulls?q=is%3Apr) |
| Board | [Jira, project KAN](https://berzan669.atlassian.net/jira/software/projects/KAN/boards/1) (login needed), [flow data from GitHub](process/flow-metrics.csv) |
| Process and improvements | [Kanban process, metrics, two improvements](process/kanban.md), [risk register](process/risk-register.md) |
| Client and elicitation | [Role card](requirements/elicitation/simulated-client-profile.md), [document analysis](requirements/elicitation/document-analysis-01.md), [session 01](requirements/elicitation/interview-01.md), [session 02](requirements/elicitation/interview-02.md), [session 03 with the acceptance](requirements/elicitation/interview-03.md), [independent review](requirements/independent-review.md) |
| Requirements | [SRS](requirements/srs.md), [requirements register with traceability](requirements/requirements.md) |
| Changes | [Change log CR-00 to CR-08](requirements/change-log.md) |
| Diagrams | [UML models](design/uml.md): use case, class, state and two sequence diagrams |
| Decision records | [Architecture decisions AD-01 to AD-09](design/architecture.md#3-decisions-and-trade-offs) |
| TDD | [26 cycles with failing and passing output](tdd/README.md) |
| Tests | [Requirement to test](requirements/requirements.md#traceability-system-requirements-to-tests), [fault injection](testing/fault-injection.md), [browser test](testing/browser-test.md), [performance test](testing/performance-test.md), [usability test](testing/usability-test.md) |
| CI | [Pipeline](../.github/workflows/ci.yml), [run history](https://github.com/berzang/team13-helpdesk/actions), [failed run and correction](process/ci-failure-analysis.md) |
| Reviews and contributions | [Contributions](process/contributions.md) |
| Installation | [Quick start](../README.md#quick-start-with-docker), [first steps for users](../README.md#first-steps), [independent setup attempt](testing/setup-attempt.md) |
| Release and rollback | [Release and rollback](process/release.md), [releases](https://github.com/berzang/team13-helpdesk/releases) |
| Defects | [Defect log D-01 to D-08](defects/defect-log.md) |
| Demo and defense | [Demo plan and defense preparation](process/demo-and-defense.md) |
| Tools and licenses | [Tools and dependencies](process/tools-and-dependencies.md) |
| Use of AI | [AI usage log](process/ai-usage-log.md) |

## One requirement from its source to the release

Example: SR-23, give a ticket to another technician.

| Step | Evidence |
| --- | --- |
| Source | Question 12 in [session 02](requirements/elicitation/interview-02.md): a ticket was stuck when a technician was ill |
| Change request | CR-07 in the [change log](requirements/change-log.md) |
| Requirement | SR-23 in the [requirements register](requirements/requirements.md) |
| Failing test | [SR-23-red.txt](tdd/SR-23-red.txt) |
| Passing test | [SR-23-green.txt](tdd/SR-23-green.txt) |
| Client review | [PR 18](https://github.com/berzang/team13-helpdesk/pull/18): the client asked for a reason and a filter |
| Second cycle | [SR-23-reason-red.txt](tdd/SR-23-reason-red.txt), [SR-23-reason-green.txt](tdd/SR-23-reason-green.txt) |
| Later change | CR-08 after [session 03](requirements/elicitation/interview-03.md): the requester does not see the reason, [CR-08-red.txt](tdd/CR-08-red.txt), [CR-08-green.txt](tdd/CR-08-green.txt) |
| Code | `Ticket.reassign` in `src/main/java`, tests in `TicketReassignTest` |
| Release | Since `v0.9.0`; the later change since `v1.0.1` |

## Still open

| Item | Card | Where the result will be |
| --- | --- | --- |
| Usability test with 5 students | KAN-28 | [Usability test](testing/usability-test.md) |
| Rehearsal of the demo with all members | KAN-32 | [Demo and defense](process/demo-and-defense.md) |
