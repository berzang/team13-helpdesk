# Controlled Fault Injection (KAN-23)

| | |
| --- | --- |
| Date | 2026-12-29 |
| Member | Mert Erten |
| Type | **Controlled exercise.** The fault was made on purpose, only in an isolated copy (`git worktree`), and was never committed |
| Tested version | `main` at commit `39fe439` |
| Rule | A technician can have at most 5 open tickets; a further assignment is rejected |
| Requirement | [SR-06](../requirements/requirements.md#system-requirements) |

## Changed line

File: `src/main/java/edu/team13/helpdesk/ticket/domain/Ticket.java`, line 26

```diff
-    public static final int MAX_OPEN_TICKETS_PER_TECHNICIAN = 5;
+    public static final int MAX_OPEN_TICKETS_PER_TECHNICIAN = 6;
```

## Guess before the test run

Question: which test will fail? Mert's answer (translated from Turkish): "open ticket". This names the topic, the limit of open tickets, but no specific test.

## Result with the fault

187 tests run, **6 failed**, 0 errors. Full output: [fault-injection-fault.txt](fault-injection-fault.txt)

| Level | Failed test | What it checks |
| --- | --- | --- |
| Domain | `TicketAssignmentTest.rejectsAssignmentWhenTechnicianHasFiveOpenTickets` | Assignment to a technician with 5 open tickets is rejected |
| Domain | `TicketReassignTest.newTechnicianWithFourOpenTicketsIsAcceptedAndWithFiveRejected` | The same limit applies to a reassignment (SR-23) |
| Service | `ParallelAssignmentTest.secondAssignmentIsRejectedWhileFirstOneIsNotCommitted` | Two assignments at the same time do not break the limit (SR-07) |
| Service | `ParallelAssignmentTest.reassignmentIsRejectedWhileLastFreePlaceIsTaken` | An assignment and a reassignment at the same time do not break the limit |
| API | `TicketApiIntegrationTest.rejectsSixthOpenTicketForTechnicianWithConflict` | The sixth ticket gets status 409; with the fault it got 200 |
| Acceptance | `AcceptanceTest.sc02SixthOpenTicketGoesToAnotherTechnician` | Scenario SC-02; with the fault the sixth ticket got 200 instead of 409 |

The topic of the guess was right: all six tests check the limit of open tickets. The other 181 tests passed.

## Result after the rule was restored

The rule was restored with `git restore .` in the copy. 187 tests run, **0 failed**, 0 errors. Full output: [fault-injection-restored.txt](fault-injection-restored.txt)

## How the tests were run

The tests were run on Berzan's computer with Temurin JDK 27. All tests were started with `./mvnw -o -B test -Djacoco.skip=true -DforkCount=3 -DreuseForks=true` and `JAVA_TOOL_OPTIONS="-XX:TieredStopAtLevel=1 -XX:+UseSerialGC"`. The options only make the run faster. Both runs used the same command. The project targets Java 21, which CI uses.

## Limits of this exercise

- Only one rule was broken. The result says nothing about the tests of other rules.
- At the time of this exercise the web page had its own copy of the limit (`MAX_OPEN_TICKETS` in `app.js`). It was not changed here, and no test failed because the two values were different. This was corrected afterwards as defect [D-07](../defects/defect-log.md).

## What we learned

Mert: "The program worked normally. Only the tests noticed the wrong limit." (translated from Turkish)
