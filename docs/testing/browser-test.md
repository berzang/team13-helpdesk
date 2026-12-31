# Browser Test (KAN-38)

`BrowserTest` starts the application, opens the page in Chrome without a window (Selenium) and uses it like a user. It runs with all other tests, also in CI on H2 and on PostgreSQL. A failed browser test stops the image and the release.

## What is checked

| Test | Requirement |
| --- | --- |
| `ticketIsReportedAssignedReopenedAndClosed`: Sara reports a problem, Selin assigns it, Tarik resolves it, Sara opens it again, Tarik resolves it again, Sara closes it. The history shows all eight entries with names | SR-21, SR-22, scenario SC-01 |
| `technicianWithFiveOpenTicketsCannotBeChosen` | SR-06, SR-21 |
| `typedTextStaysWhenTheListChanges` | SR-21, defect D-06 |
| `reasonOfHandoverIsHiddenFromTheRequester`, added on 2026-12-31 | SR-23, CR-08 |
| `requesterIsNotToldAboutWorkBeforeItStarted`, added on 2026-12-31 | SR-21, defect D-08 |
| `wrongPasswordShowsMessageAndKeepsLoginForm` | SR-17, SR-21 |
| `htmlInATitleIsShownAsText`: a title with HTML code cannot change the page | SR-21 |

## Do the tests notice a fault?

The page already worked, so the first five tests were green from the beginning and are **not** a TDD cycle. The two tests of 2026-12-31 failed first ([cycle 26](../tdd/README.md)). To check that they can fail, five faults were put into a copy of the page on 2026-12-30:

| Fault in the copy | Test that failed |
| --- | --- |
| The button "No, open it again" closes the ticket | `ticketIsReportedAssignedReopenedAndClosed` |
| A technician with 5 open tickets can be chosen | `technicianWithFiveOpenTicketsCannotBeChosen` |
| The typed text is not filled in again | `typedTextStaysWhenTheListChanges` |
| No message after a wrong password | `wrongPasswordShowsMessageAndKeepsLoginForm` |
| The title is inserted as HTML | `htmlInATitleIsShownAsText` |

All five tests failed ([output](browser-test-fault.txt)). With the correct page all 193 tests of that day passed on H2 and on PostgreSQL.

## A problem on the way

At first, every click after the first login was ignored. The page was correct: Chrome knows `demo1234` as a leaked password, and its warning blocked the page. The test turns this warning off. In a normal browser a user can simply close it.

## Limits

- Only Chrome is tested, in one window size. Firefox, Safari and phones are not covered.
- Colors, layout and accessibility are not checked.
- The filters are tested through the API, not in the browser.
