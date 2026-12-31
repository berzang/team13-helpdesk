# Defect Log

| ID | Date found | Found by | How found | Class | Requirement | Severity | Status |
| --- | --- | --- | --- | --- | --- | --- | --- |
| D-01 | 2026-12-22 | Claude (AI assistant), working for Berzan Geçit | 28 scripted API calls against the running application | Input validation | SR-01, SR-02 | Low | Fixed |
| D-02 | 2026-12-22 | Claude (AI assistant), working for Berzan Geçit | Script that sent 20 assignment requests at the same time | Concurrency | SR-06, SR-07 | High | Fixed |
| D-03 | 2026-12-25 | Claude (AI assistant), working for Berzan Geçit | Check of the CI runs of PR #4 | Configuration (pipeline) | ORG-01 | Medium | Fixed |
| D-04 | 2026-12-28 | Claude (AI assistant), working for Berzan Geçit | Check of the running application | Input validation | SR-05 | Low | Fixed |
| D-05 | 2026-12-28 | Claude (AI assistant), working for Berzan Geçit | Reading `TicketService` while fixing D-04 | Logic (order of the permission check) | SR-05, SRS §4.3 | Medium | Fixed |
| D-06 | 2026-12-28 | Claude (AI assistant); confirmed by Abdulatif Favaz in the review of PR #17 | Use of the page in a browser | Logic (state of the page) | SR-21, NFR-02 | Medium | Fixed |
| D-07 | 2026-12-29 | Mert Erten, controlled fault injection (KAN-23) | Limit changed in an isolated copy | Logic (rule written twice) | SR-06, SR-11, SR-21 | Low | Fixed |
| D-08 | 2026-12-31 | Moaaz Alhamoud as the client | Use of the page before [session 03](../requirements/elicitation/interview-03.md) | Logic (text for a status) | SR-21 | Low | Fixed |

**Pattern.** D-01, D-04 and D-05 have the same reason: the tests used only valid input or an existing technician. The lesson is to test every new request also with a missing field, a wrong type, an unknown value and a user without permission. D-02, D-03 and D-07 were found by checks that go beyond normal tests: parallel requests, reading the CI runs and a fault on purpose. D-06 and D-08 were only seen by using the page.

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

## D-04 – Wrong input gives a wrong or unclear message

**Steps to reproduce**
1. Log in as `supervisor@helpdesk.test`.
2. `POST /api/tickets/{id}/assign` with `{}` or with `{"technicianId": "abc"}`.

**Expected:** 400 with a message about `technicianId`.

**Actual:** 400 with `request body is not valid JSON`, although the JSON is valid.

The check of the fix on the running application found two more cases: `GET /api/tickets/abc` answered `For input string: "abc"`, and a list (`[]`) instead of an object was also called invalid JSON.

**Root cause:** `technicianId` was a `long`, which cannot be empty, so Jackson failed before our code ran. `ApiExceptionHandler` explained only unknown enum values and called every other problem invalid JSON.

**Why tests missed it:** The integration tests only sent assignments with a valid id. This is the same kind of gap as in D-01.

**Fix:** `technicianId` is a `Long`, and `TicketService.assign` answers `technicianId is required`. A field or an address value with a wrong type now gives `<name> has an invalid value`, and a body that is not an object gives `request body must be a JSON object`.

**Regression test:** `TicketApiIntegrationTest`: `rejectsAssignmentWithoutValidTechnicianIdWithClearMessage` (3 cases), `rejectsTextInsteadOfNumberInAddressWithClearMessage` (2 cases), `rejectsListInsteadOfObjectWithClearMessage`

**Prevention:** Tests for a new request body should include a missing field and a field with a wrong type.

## D-05 – Assignment shows other roles which users exist

**Steps to reproduce**
1. Log in as `student@helpdesk.test` and create a ticket.
2. `POST /api/tickets/{id}/assign` with the id of a user that does not exist, then with the id of a user that exists.

**Expected:** 403 in both cases, because only a supervisor assigns tickets. The decision table in SRS §4.3 checks the role first.

**Actual:** 404 `user 999999 not found` for an unknown id and 403 for an existing id. The answers show which user ids exist. The assignment itself was always rejected.

**Root cause:** `TicketService.assign` loaded the technician before `Ticket.assign` checked the role.

**Why tests missed it:** The tests for the role used an existing technician.

**Fix:** `TicketService.assign` checks the role before it reads the technician. The check in `Ticket.assign` stays.

**Regression test:** `TicketApiIntegrationTest.assignmentByOtherRolesDoesNotRevealWhichUsersExist` (requester and technician)

**Prevention:** The service checks the permission before it loads data for the request.

| Evidence for D-04 and D-05 | File |
| --- | --- |
| Failing tests before the fix (5 failures) | [D-04-red.txt](D-04-red.txt) |
| Passing tests after the fix (138/138) | [D-04-green.txt](D-04-green.txt) |
| The two more cases of D-04 before the fix (3 failures) | [D-04-more-red.txt](D-04-more-red.txt) |
| All tests after the second fix (146/146) | [D-04-more-green.txt](D-04-more-green.txt) |

## D-06 – Typed text is lost when the list changes

**Steps to reproduce**
1. Log in as `student@helpdesk.test` and type a title and details into the report form.
2. Change the status filter of the ticket list next to the form.

**Expected:** The list changes and the typed text stays.

**Actual:** The whole page is drawn again and the form is empty.

**Root cause:** `draw` in `app.js` creates the form and the list together. The text existed only in the old form, which was replaced.

**Why the checks missed it:** The page was checked action by action. Nobody used the list while a form was half filled.

**Fix:** `keepDraft` stores what the user types and fills it in when the form is drawn again. This also helps when the user opens a ticket in between or when the session ends. The same is done for the solution text of the technician. The text is deleted after sending, after logout and when another user logs in.

**Also changed after the review:** The list of supervisors and technicians shows the technician. A ticket without a priority no longer shows "Medium" in the box, because this looked like a saved value.

| Evidence | File |
| --- | --- |
| Check in the browser before and after the fix | [D-06-check.txt](D-06-check.txt) |
| Review that requested the change | [PR #17](https://github.com/berzang/team13-helpdesk/pull/17) |

**Prevention:** A check of the page includes leaving a half-filled form. Since 2026-12-30 `BrowserTest.typedTextStaysWhenTheListChanges` checks this in every CI run ([browser test](../testing/browser-test.md)).

## D-07 – The web page has its own copy of two limits

**Steps to reproduce**
1. Change `MAX_OPEN_TICKETS_PER_TECHNICIAN` in `Ticket.java` from 5 to 6, as in the [fault injection](../testing/fault-injection.md).
2. Give a technician 5 open tickets and open the page as a supervisor.

**Expected:** The page shows "5 of 6" and allows one more assignment.

**Actual:** The page shows "5 of 5" and disables the technician, although the server would accept the ticket. The limit of 2 reopens had the same problem.

**Root cause:** `app.js` contained the numbers 5 and 2 a second time. With the current limits both copies were equal, so users never saw a wrong value.

**Why tests missed it:** All tests check the server. No test compared the page with the rules.

**Fix:** `GET /api/rules` returns the limits of the class `Ticket`, and the page uses only these values.

**Regression test:** `WebInterfaceTest.pageGetsTheLimitsOfTheRulesFromTheServer`. In addition, a copy with the limit 6 was opened in a browser on 2026-12-29: the page showed "5 of 6" and assigned the sixth ticket.

| Evidence | File |
| --- | --- |
| Failing test before the fix | [D-07-red.txt](D-07-red.txt) |
| Passing tests after the fix (188/188) | [D-07-green.txt](D-07-green.txt) |

**Prevention:** A value of a business rule has one place. The page asks the server for it.

## D-08 – The page says that a technician is working before the work has started

**Steps to reproduce**
1. Report a ticket as `student@helpdesk.test` and assign it to a technician as a supervisor.
2. Open the ticket as the student before the technician presses **Start work**.

**Expected:** The page says that the ticket has a technician, but that the work has not started.

**Actual:** "A technician is working on your ticket."

**Root cause:** `waitingText` in `app.js` knew only two cases for a requester, NEW and everything else.

**Why tests missed it:** The browser test read the texts after an action, but not the text for a requester who waits.

**Fix:** ASSIGNED has its own text: "A technician has your ticket but has not started yet."

**Regression test:** `BrowserTest.requesterIsNotToldAboutWorkBeforeItStarted`

| Evidence | File |
| --- | --- |
| Failing test before the fix, together with CR-08 | [CR-08-red.txt](../tdd/CR-08-red.txt) |
| Passing tests after the fix (196/196) | [CR-08-green.txt](../tdd/CR-08-green.txt) |

**Prevention:** Every status needs a text that is true for every role. The client tries the page before a release is accepted.
