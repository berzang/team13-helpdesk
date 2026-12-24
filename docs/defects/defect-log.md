# Defect Log

| ID | Date found | Found by | How found | Requirement | Severity | Status |
| --- | --- | --- | --- | --- | --- | --- |
| D-01 | 2026-12-22 | Claude (AI assistant), working for Berzan Geçit | 28 scripted API calls against the running application | SR-01, SR-02 | Low | Fixed |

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
