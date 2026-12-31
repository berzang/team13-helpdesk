# Independent Review of the Requirements

| | |
| --- | --- |
| Reviewer | A person outside the team who does not take this course and did not work on the product. This person is neither the instructor nor a member of another project team |
| Date | 2026-12-31 |
| Form | Written answers to four questions, by message |
| Reviewed | Five rules in a short Turkish summary: SR-01, SR-06, SR-11 and SR-12, SR-19, SR-23. The reviewer did **not** read the [requirements register](requirements.md) |
| Recorded by | Berzan Geçit. The summary was written, the answers were translated and compared with the register with an AI assistant ([AI usage log](../process/ai-usage-log.md)) |

**Result:** The reviewer found no contradiction and said that all five rules can be tested when some details are clear. Most of these details are in the register but were missing in our summary. Five cases are not covered by any requirement.

## Points that the register already answers

| Question of the reviewer | Answer | Where |
| --- | --- | --- |
| Are "requester" and "student" the same? Can staff report a problem? | A requester is a student or a staff member. Our summary used both words | [SRS 1.3](srs.md#13-definitions-and-glossary) |
| Does an "open ticket" include work that has not started? | Yes, ASSIGNED and IN_PROGRESS | SR-06 |
| What does "escalated" do? | It is shown separately on the dashboard. The priority does not change and nobody gets a message | SR-19 |
| Does the limit of 5 also apply when a ticket is given to somebody else? | Yes | SR-23 |
| Can a technician with 6 tickets get a 7th one by a reopen? | Yes, a reopened ticket always returns to its technician | SR-06 |
| When does the time start, and is a ticket escalated at exactly 4 hours? | At the creation. Not at exactly 4 hours, only later. The tests set the time, so nobody has to wait | SR-19, `TicketEscalationTest` |
| Is a reason accepted that contains only spaces? | No | SR-23, `TicketReassignTest.rejectsMissingReason` |
| Who sets the priority? | Only the supervisor | SR-04 |
| Who can reopen a solved ticket? | Only its requester, at most twice, while it is RESOLVED | SR-11 |
| Does the new technician see the reason of the handover? | Yes. Only the requester does not | SR-23 |

## Points that are really open

| Case | What happens today | Decision of the team |
| --- | --- | --- |
| An urgent ticket is assigned, but the technician never starts | It is not overdue and not escalated, because "response" means the assignment (session 01). The supervisor sees it only in the list | Known limitation, question for the client in the next version |
| Nobody closes a solved ticket | It stays RESOLVED. A supervisor can close it | Known limitation |
| A supervisor closes a ticket before the requester can object | The ticket is final. The requester has to report a new one | Known limitation |
| There is no last day for a reopen | A RESOLVED ticket can be reopened at any time | Known limitation |
| A ticket was reported by mistake | It cannot be cancelled. It has to go through the normal steps | Known limitation |

## What we changed

- "Resolved" and "Closed" are now explained in the [glossary](srs.md#13-definitions-and-glossary), because the reviewer had to guess the difference.
- The five open cases are listed in the [final report](../final-report.md#10-known-limitations).
- No rule was changed. New rules need a decision of the client, and new functions are not added on the last day (risk R-02).

**Lesson:** A short version of a rule is not the rule. Three of the most important points of the reviewer (what "open" means, who sets the priority, the limit at a handover) were only unclear because our summary left them out.
