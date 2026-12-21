# TDD Cycles

Each cycle has a RED commit (failing test + saved output), a GREEN commit (implementation + passing output) and, where useful, a REFACTOR commit.

| # | Member | Requirement | Test | RED | GREEN | REFACTOR |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Berzan Geçit | SR-03 | `TicketTest.newTicketStartsAsNewWithoutPriorityOrTechnician` | [output](SR-03-red.txt) – compilation fails: `Ticket`, `TicketStatus`, `Category`, `Actor`, `Role` do not exist | | |
