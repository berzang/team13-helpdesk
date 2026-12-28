# Defect Log

| ID | Date found | Found by | How found | Requirement | Severity | Status |
| --- | --- | --- | --- | --- | --- | --- |
| D-01 | 2026-12-22 | Claude (AI assistant), working for Berzan Geçit | 28 scripted API calls against the running application | SR-01, SR-02 | Low | Fixed |
| D-02 | 2026-12-22 | Claude (AI assistant), working for Berzan Geçit | Script that sent 20 assignment requests at the same time | SR-06, SR-07 | High | Fixed |
| D-03 | 2026-12-25 | Claude (AI assistant), working for Berzan Geçit | Check of the CI runs of PR #4 | ORG-01 | Medium | Fixed |

## D-01 – Unknown category returns 400 without an explanation

**Steps to reproduce**
1. Log in as `student@helpdesk.test`.
2. `POST /api/tickets` with `{"title": "Printer jam", "description": "desc", "category": "PRINTER", "location": "B204"}`.

**Expected:** 400 with a message that names the allowed categories.

**Actual:** 400 with Spring's default problem body and no `detail`, so the user cannot tell which field is wrong.

**Root cause:** The category is converted from JSON to the `Category` enum before our code runs. When the value is unknown, Jackson throws `InvalidFormatException`, which Spring wraps in `HttpMessageNotReadableException`. `ApiExceptionHandler` had no handler for this exception, so the default response was used. Our own validation in `Ticket.create` only covers a missing category, not an unknown one.

**Why tests missed it:** The domain tests use the `Category` enum directly, so an unknown value cannot occur there. The integration tests only sent valid categories.

**Fix:** `ApiExceptionHandler` now handles `HttpMessageNotReadableException`. For an unknown enum value it returns `"<field> must be one of: <values>"`. Any other unreadable body returns `"request body is not valid JSON"`. The same rule therefore also covers `priority`.

**Regression test:** `TicketApiIntegrationTest.rejectsUnknownCategoryWithClearMessage`

**Added after review:** Abdulatif Favaz noticed in the review of PR #2 that the other two cases of the fix had no test. `rejectsUnknownPriorityWithClearMessage` and `rejectsMalformedJsonWithClearMessage` now cover them.

| Evidence | File |
| --- | --- |
| Failing test before the fix | [D-01-red.txt](D-01-red.txt) |
| Passing tests after the fix (61/61) | [D-01-green.txt](D-01-green.txt) |

**Prevention:** Integration tests for new endpoints should include at least one invalid enum value and one malformed body.

## D-02 – Parallel assignments can exceed the 5-ticket limit

**Steps to reproduce**
1. Create a technician with 4 open tickets and two more tickets with status NEW and a priority.
2. Assign both tickets to this technician at the same time.

**Expected:** One assignment is accepted and the other is rejected. The technician has 5 open tickets.

**Actual:** Both assignments are accepted and the technician has 6 open tickets. With the script, 6 of 20 parallel requests were accepted for a technician without open tickets.

**Root cause:** `TicketService.assign` counts the open tickets of the technician and then saves the assignment. Nothing connected two requests for the same technician, so the second request counted before the first one was committed. The `@Version` field did not help, because the two requests change two different tickets.

**Why tests missed it:** The domain tests pass the number of open tickets as a parameter, and the integration tests send one request at a time.

**Fix:** `assign` reads the technician with `UserAccountRepository.findWithLockById`, which locks the row of this user until the transaction ends. A second assignment to the same technician waits, counts again and is rejected. Assignments to other technicians do not wait.

**Regression test:** `ParallelAssignmentTest.secondAssignmentIsRejectedWhileFirstOneIsNotCommitted`. It holds the first transaction open while the second one runs, so the result does not depend on luck.

| Evidence | File |
| --- | --- |
| Failing test before the fix (6 open tickets instead of 5) | [D-02-red.txt](D-02-red.txt) |
| Passing tests after the fix (98/98) | [D-02-green.txt](D-02-green.txt) |

**Prevention:** A rule that counts several rows needs a lock or a database constraint and a test with two open transactions.

## D-03 – CI accepts files with unresolved merge conflict markers

**Steps to reproduce**
1. Merge `main` into a branch and commit a documentation file that still contains conflict markers.
2. Push the branch of an open pull request.

**Expected:** The CI run fails.

**Actual:** The run was green. This happened with commit `0f6cb9f` in PR #4: two documentation files contained markers. Ali Berkay removed them two minutes later in `8588d37`, so they did not reach `main` as file content.

**Root cause:** The pipeline only compiled the code and ran the tests. Markers in a Java file break the compilation, but nothing checked documentation files.

**Fix:** The new CI step `Reject unresolved merge conflicts` searches all tracked files for lines that start with a conflict marker and fails the run when it finds one. It runs before the build, so the answer comes early.

**Check of the fix:** The script of the step was run on the old commit `0f6cb9f` and on the current files.

| Evidence | File |
| --- | --- |
| Green CI run of the commit with markers | [D-03-red.txt](D-03-red.txt) |
| The step fails on the old commit and passes on the current files | [D-03-green.txt](D-03-green.txt) |

**Prevention:** Documentation is part of the product, so the pipeline has to check it too.
