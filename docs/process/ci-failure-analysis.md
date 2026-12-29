# CI Failure Analysis (KAN-26)

**This was a controlled exercise.** All earlier runs of the pipeline were green, so there was no real failure to analyze. On 2026-12-30 the team pushed a wrong change on purpose to a separate branch. The fault never reached `main`.

| | |
| --- | --- |
| Pull request | [PR #24](https://github.com/berzang/team13-helpdesk/pull/24), closed without merging |
| Member | Berzan Geçit |
| Rule | [SR-15](../requirements/requirements.md#deadlines-and-dashboard): a ticket checked exactly at its deadline is not overdue |
| Failed run | [52620654676](https://github.com/berzang/team13-helpdesk/actions/runs/52620654676), commit `f0ea364`, 2026-12-30 00:46 |
| Corrected run | [52621575808](https://github.com/berzang/team13-helpdesk/actions/runs/52621575808), commit `0b5be09`, 2026-12-30 00:52 |

## The fault

```diff
-        return status == TicketStatus.NEW && now.isAfter(getResponseDeadline());
+        return status == TicketStatus.NEW && !now.isBefore(getResponseDeadline());
```

The code still compiles and looks almost the same. The only difference is the exact moment of the deadline: with the fault, the ticket is already overdue at this moment.

## What the pipeline did

| Job | Failed run | Corrected run |
| --- | --- | --- |
| Build and test | **failed** after 78 seconds, step "Build and run tests" | passed |
| Tests on PostgreSQL | **failed** after 79 seconds | passed |
| Build image and smoke test | **skipped**, because it needs both other jobs | passed |

No image was built from the wrong code. This is the purpose of the order of the jobs.

## How the cause was found

1. The pull request showed a red cross. The report "JUnit results" said: 185 passed, 3 failed.
2. The three failed tests all check the same rule:

   | Test | Message |
   | --- | --- |
   | `TicketDeadlineTest.newTicketIsNotOverdueExactlyAtDeadline` | expected false, but was true |
   | `DashboardSummaryTest.onlyNewTicketAfterItsDeadlineIsCountedAsOverdue` | expected 1 overdue ticket, but was 2 |
   | `AcceptanceTest.sc03DashboardShowsOverdueAndEscalatedTickets` | `overdue` expected 1, but was 2 |

3. The name of the first test already describes the problem. Both jobs failed with the same tests, so the database was not the reason.
4. The only changed line in the pull request was the comparison in `Ticket.isOverdue`.

## Correction

The second commit restored the comparison, and all three jobs passed. No test was changed.

## What we learned

- Tests for the exact limit are necessary. Tests with "one hour before" and "one hour after" would not have found this fault.
- The small domain test shows the cause faster than the acceptance test, because it contains only one rule.
- The step "Publish test report" was also red. It fails on purpose when a test fails, so it is not a second problem.

## Limits of this exercise

- The fault was known before the run, so the time to find it says nothing about a real failure. Both commits were prepared on the same evening and pushed one after the other.
- GitHub did not technically block the merge of the red pull request, because branch protection is not available for a private repository with a free account. The rule "no merge without green CI" ([ORG-01](../requirements/requirements.md#organizational-development-requirements)) is kept by the members. The protection can be turned on when the repository is public.
