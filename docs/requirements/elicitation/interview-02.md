# Elicitation Session 02 – Validation of Open Questions

| | |
| --- | --- |
| Technique | Structured interview with an option sheet |
| Date | 2026-12-28 |
| Interviewer | Ali Berkay Eren |
| Interviewee | Moaaz Alhamoud, role-playing the **Head of the IT Support Unit** (simulated client, see [role card](simulated-client-profile.md)) |
| Recorded by | Berzan Geçit |
| Simulation notice | The client is simulated. Answers come from the agreed role-player, not from a real organization. |
| Format | The team prepared questions with options and recommended one option for questions 2 to 8. The group read the sheet together. The client could accept the recommendations, change them or reject them, and gave the final answers in a short multiple-choice form. The question sheet and the recommendations were drafted with an AI assistant (see the [AI usage log](../../process/ai-usage-log.md)). |

## Goals of this session

1. Answer the questions left open in [session 01](interview-01.md) (OQ-01 to OQ-03).
2. Decide the gaps G-2 to G-6 that the team found while checking the models against the running application ([uml.md §7](../../design/uml.md#7-known-gaps-and-limitations)).
3. Decide what happens to tickets that are not answered in time.

## Questions and answers

"Accepted" means the client accepted the team's proposal without change. The reasons in the table are the team's reasons for the proposal, not statements of the client.

| # | Question | Answer | Reason given by the team | Other options on the sheet |
| --- | --- | --- | --- | --- |
| 1 | What is the biggest problem today? (second part of OQ-01) | Chosen from a list of four: **everyone says their request is urgent** | – (no proposal) | Requests get lost; two people do the same work; tickets are closed without a solution |
| 2 | Who may create a ticket? (OQ-02, G-3) | Accepted: only requester accounts (students and staff) | A technician can create a ticket today, but cannot confirm or reopen it | Every logged-in user; technicians also for people who call |
| 3 | Which information is required? (OQ-03) | Accepted: title, description, category and location | Only necessary personal data; the requester is known from the account | Also a phone number; also a device number |
| 4 | A technician has 5 open tickets and an old ticket is reopened. What happens? (G-2) | Accepted: the ticket returns to the same technician, who may then have 6 | This technician knows the problem; the requester should not wait | Back to the supervisor for a new assignment; no reopen until the technician has room |
| 5 | May the priority of a closed ticket be changed? (G-4) | Accepted: no | A closed ticket is a record of the past | Yes, the supervisor may correct it |
| 6 | When does the response time start if the priority is raised later? (G-5) | Accepted: at the creation of the ticket, as today | The requester has been waiting since then | When the priority is set |
| 7 | What happens to a ticket that is not answered in time? | Accepted: it is **escalated** and shown separately on the dashboard. HIGH after 4 hours, MEDIUM after 48 hours, LOW never | Urgent work must stand out; an automatic higher priority would break the rule that only the supervisor sets it | The overdue number is enough; the system raises the priority by one level |
| 8 | Should a late assignment stay visible afterwards? (G-6) | Accepted: not in this release | The assignment time is already stored | Show "answered late" on the ticket |
| 9 | Should a rule from session 01 change (5 open tickets, 2 reopens, 4/24/72 hours)? | No, all rules stay | – (no proposal) | Change the limit, the number of reopens or the times |
| 10 | What must be ready by 1 January? (at most two) | Escalation (7) and the locked priority of closed tickets (5) | – (no proposal) | Only requester accounts create tickets (2) |

### Follow-up questions on the same evening

The sheet did not say what applies while a ticket has no priority (question 11). Later the team saw that an assigned ticket could not be given to someone else, although the [role card](simulated-client-profile.md) names the problem of a sick technician (question 12). Berzan passed both questions on to the client after the session.

| # | Question | Answer | Reason given by the team | Other option |
| --- | --- | --- | --- | --- |
| 11 | Should a ticket that still has no priority also be escalated after 48 hours? | Accepted: yes, like a MEDIUM ticket | A ticket that nobody looked at must not be forgotten | Only tickets with a priority are escalated |
| 12 | May the supervisor give an assigned ticket to another technician, for example when a technician is ill? | Yes, also after the technician has started to work | Without this rule the ticket is stuck | Only before the work has started |

For question 12 the client then chose two of four additions that the team suggested: a filter that shows all active tickets of one technician, and a short reason when a ticket is given to someone else. A handover note and a message to the previous technician were not chosen.

## Findings

- The answer to question 1 confirms the urgency conflict from the role card. Escalation separates late tickets that the supervisor marked as urgent from all other late tickets.
- In session 01 (F4) an overdue ticket was only displayed, with no other action. Question 7 changes this decision.
- Question 5 changes the implemented rule SR-04, which allowed a new priority in every state.
- Questions 6 and 7 together mean: a NEW ticket that is raised to HIGH more than 4 hours after its creation is escalated at once.
- Question 4 does not change the limit of 5 (question 9). The limit applies to new assignments, a reopened ticket is the only exception.

## Decisions

| Decision | Change request | Release |
| --- | --- | --- |
| Escalate unanswered HIGH and MEDIUM tickets | CR-02 | This release |
| Lock the priority of closed tickets | CR-03 | This release |
| Only requester accounts create tickets | CR-04 | After the two changes that the client chose; for the current status see the [change log](../change-log.md) |
| A reopened ticket may exceed the limit of 5 | CR-05 | This release (clarification and test, the code already works this way) |
| Show late assignments afterwards | – | Deferred |
| Give a ticket to another technician | CR-07 | This release |

## Open points

- The first part of OQ-01 (how problems are reported today) was not answered. The assumption from the role card stays: email, phone and walk-in.
- Details of question 12: the client confirmed in the review of [PR #18](https://github.com/berzang/team13-helpdesk/pull/18) that the new technician starts the work again, that the limit of 5 applies and that the history shows both names and the reason. That the first assignment time stays (part of assumption AS-07) is to be confirmed in the client acceptance session.
