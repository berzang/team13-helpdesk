# Elicitation Session 03 – Client Acceptance

| | |
| --- | --- |
| Technique | Structured interview after the client had used the product |
| Date | 2026-12-31, afternoon, video call |
| Interviewer | Berzan Geçit |
| Interviewee | Moaaz Alhamoud, role-playing the **Head of the IT Support Unit** (simulated client, see [role card](simulated-client-profile.md)) |
| Recorded by | Berzan Geçit |
| Simulation notice | The client is simulated. Answers come from the agreed role-player, not from a real organization. |
| Format | Seven open questions without a recommendation. In session 02 the client accepted every recommendation of the team, so this time the team gave none. The questions were drafted and this record was translated from Turkish with an AI assistant (see the [AI usage log](../../process/ai-usage-log.md)). The answers are the client's own |

**Result: accepted with two conditions.** The first condition is met in this change (CR-08). The second one, the [usability test](../../testing/usability-test.md) with 5 people, was carried out later on the same day and passed.

## Questions and answers

| # | Question | Answer of the client |
| --- | --- | --- |
| 1 | Did you use the page yourself? Was something missing or difficult? | Yes, it is simple and easy in general. Three things were wrong: **(a)** the requester can read the reason when a ticket is given to another technician. "Tarik is ill" appeared on the screen of the student. The form has a warning, but this is not enough. **(b)** When the ticket is only assigned, the student reads "A technician is working on your ticket", although nobody has started. **(c)** The list does not show until when a ticket must be answered |
| 2 | The student sees the name of the technician. Should it stay? | Yes. The student knows that somebody owns the ticket and who will come. But only the name, no personal information such as an illness |
| 3 | The list can be filtered by status and by technician. Is this enough? | Enough for daily work, not for busy weeks. The newest ticket is on top, but urgent and overdue tickets should be seen first. A filter by priority and a search are missing |
| 4 | A ticket is assigned to Tarik at 10:00 and given to Deniz at 13:00. Which time counts as the response? | 10:00. "Response" means that a technician got the ticket. 13:00 is an internal handover. It should stay visible in the history, so that a delay is not hidden |
| 5 | Technicians see all tickets, a student only the own ones. Is this right? | Yes. Two technicians do not work on the same problem, and the work of an ill technician is known. A student must not see the ticket of somebody else. The client tried it and could not open one |
| 6 | Do you accept this version? | **Yes, with two conditions:** the reason of a handover is hidden from the student, and the usability test with 5 people is carried out. Reporting, priority, assignment and handover work |
| 7 | What should come first in the next version? | Urgent and overdue tickets at the top of the list, because everybody says "mine is urgent". After that, a message to the student when the ticket is solved |

The team checked the three observations of question 1 in the code. All three are correct.

## Decisions

| Decision | Record | Release |
| --- | --- | --- |
| Hide the reason of a handover from the requester (1a, 2, 6) | CR-08, SR-23 v1.7 | `v1.0.1` |
| Correct the text while nobody has started (1b) | Defect [D-08](../../defects/defect-log.md) | `v1.0.1` |
| Carry out the usability test (6) | NFR-02 | Done on 2026-12-31, 4 of 5 participants passed |
| Names of technicians stay visible (2) | SR-22 approved | – |
| Current filters are enough for this release (3) | SR-20 confirmed | – |
| The first assignment counts as the response (4) | AS-07 fully confirmed | – |
| Visibility stays (5) | SR-18 approved | – |
| Urgent and overdue tickets first, answer time in the list, filter by priority, search, message when a ticket is solved (1c, 3, 7) | – | Next release, in this order of the client: urgent and overdue first, then the message |

New functions were not added on the last day (risk R-02). CR-08 and D-08 only correct what already exists.

## Not discussed

The questions were kept short. These details of the team were not confirmed and stay *Proposed*: a priority is needed before the assignment (SR-05), two assignments at the same time (SR-07), the exact content of the history (SR-13), the health check (NFR-03) and the stored user data (NFR-04). The same is true for the assumption that the IT unit creates the accounts (AS-04).
