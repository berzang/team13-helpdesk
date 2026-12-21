# TDD Cycles

Each cycle has a RED commit (failing test + saved output), a GREEN commit (implementation + passing output) and, where useful, a REFACTOR commit.

| # | Member | Requirement | Test | RED | GREEN | REFACTOR |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Berzan Geçit | SR-03 | `TicketTest.newTicketStartsAsNewWithoutPriorityOrTechnician` | [output](SR-03-red.txt) – compilation fails: `Ticket`, `TicketStatus`, `Category`, `Actor`, `Role` do not exist | [output](SR-03-green.txt) – minimal `Ticket` with factory `create`, enums `TicketStatus`, `Priority`, `Category`, record `Actor` | No refactoring needed: the class only stores the creation data |
| 2 | Berzan Geçit | SR-01 | `TicketTest.rejects*`, `acceptsTitleOfExactly100CharactersAfterTrimming` (15 cases incl. boundaries 100/101, 2000/2001, 50/51, null/empty/blank) | [output](SR-01-red.txt) – 14 failures: no validation exists, so no exception is raised and the title is not trimmed (104 instead of 100) | [output](SR-01-green.txt) – `Ticket.create` validates category and uses one helper `requiredText` for trimming, required and maximum length checks | No refactoring needed: all text rules already share one helper |
| 3 | Berzan Geçit | SR-04, SR-05, SR-06 | `TicketAssignmentTest` (11 cases: priority by role, assign only after priority, only supervisor, only to technicians, not twice, limit 4 ok / 5 rejected) | [output](SR-04-05-06-red.txt) – compilation fails: `setPriority`, `assign`, `getAssignedAt`, `NotAllowedException`, `TicketRuleException` do not exist | [output](SR-04-05-06-green.txt) – `setPriority` and `assign` with a shared `requireRole` check; limit as constant `MAX_OPEN_TICKETS_PER_TECHNICIAN = 5` | Done in GREEN: role check extracted to `requireRole` so both methods use it |
