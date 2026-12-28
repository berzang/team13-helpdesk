# Elicitation Session 01 – Structured Interview

| | |
| --- | --- |
| Technique | Structured interview (direct stakeholder interaction), supported by [document analysis 01](document-analysis-01.md) |
| Date | 2026-12-16 |
| Interviewer | Berzan Geçit |
| Note-taker | Abdulatif Favaz |
| Interviewee | Moaaz Alhamoud, role-playing the **Head of the IT Support Unit** (simulated client, see [role card](simulated-client-profile.md)) |
| Also present | Mert Erten, Ali Berkay Eren |
| Simulation notice | The client is simulated. Answers come from the agreed role-player, not from a real organization. |
| Format | Only the starred questions were asked. For each, the development team presented a proposal based on the [option sheet](interview-01-option-sheet.md) and its feasibility within the deadline; the client accepted or changed it. |

## Goals of this session

1. Understand how service requests are handled today and what goes wrong.
2. Confirm or correct the five core capabilities in the proposal.
3. Collect the rules for status changes, reopening, assignment and response deadlines.
4. Get numbers for measurable non-functional requirements.
5. Agree on priorities and what is out of scope.

## Questions and answers

"Accepted" means the client accepted the team's proposal without change.

### A. Current situation

| # | Question | Answer / notes |
| --- | --- | --- |
| A1 ★ | How do students and staff report an IT problem today? | Not asked. Open question OQ-01. |
| A2 ★ | What are the biggest problems with the current way of working? | Not asked. Open question OQ-01. |
| A3 | Requests per day and staff numbers | Not asked |
| A4 | What would success look like? | Not asked |

### B. Creating a ticket

| # | Question | Answer / notes |
| --- | --- | --- |
| B1 ★ | Who should be allowed to create a ticket? | Not asked. Open question OQ-02. |
| B2 ★ | What information must a ticket always contain? | Not asked. Open question OQ-03. |
| B3 | Should the requester choose category and priority? | Answered under C2: requester chooses category, **cannot** set priority. |
| B4 | Duplicate reports | Not asked |

### C. Classification and priority

| # | Question | Answer / notes |
| --- | --- | --- |
| C1 ★ | Which categories? | Accepted: four fixed categories – Hardware, Software, Network, Account. |
| C2 ★ | Priority levels and what makes a request urgent? | Accepted: three levels – Low, Medium, High. **Only the supervisor sets priority**; requesters cannot. |
| C3 | Who may change priority? | Supervisor (follows from C2). |

### D. Assignment

| # | Question | Answer / notes |
| --- | --- | --- |
| D1 ★ | Who decides which technician handles a ticket? | Accepted: the supervisor assigns manually. |
| D2 | Maximum open tickets per technician? | Accepted: **at most 5 open tickets** per technician. |
| D3 | Reassignment | Not asked |
| D4 | Absent technicians | Not asked |

### E. Status workflow, resolution and reopening

| # | Question | Answer / notes |
| --- | --- | --- |
| E1 ★ | Life of a typical ticket | Accepted: New → Assigned → In Progress → Resolved → Closed. No Pending or On-hold status. |
| E2 ★ | Who may resolve, and what is recorded? | Accepted: only the **assigned technician** may resolve; a **resolution note is mandatory**. |
| E3 ★ | Can a requester reopen? How many times? | Accepted: only the **requester**, only while the ticket is **Resolved**, at most **2 times**. A reopened ticket returns to Assigned. |
| E4 | When is a ticket closed for good? | Accepted: the requester confirms the resolution, or the supervisor closes it. Automatic closure is deferred. |
| E5 | Forbidden status changes | Follows from E1: any change outside the agreed lifecycle is not allowed. |

### F. Response deadlines

| # | Question | Answer / notes |
| --- | --- | --- |
| F1 ★ | Response targets per priority | Accepted: High **4 hours**, Medium **24 hours**, Low **72 hours**. |
| F2 | What does "respond" mean? | Accepted: the ticket is **assigned** to a technician. |
| F3 | Business hours or all hours? | Accepted: **all (calendar) hours**. |
| F4 | What happens when a deadline is missed? | Accepted: the ticket is shown as **overdue** on the dashboard. No other action for now. |

### G. Dashboard and overview

| # | Question | Answer / notes |
| --- | --- | --- |
| G1 ★ | What do you need to see each morning? | Accepted: number of open, unassigned and overdue tickets, and open tickets per technician. |
| G2 | Numbers for management | Not asked |

### H. Users and permissions

| # | Question | Answer / notes |
| --- | --- | --- |
| H1 ★ | Roles and permissions | Accepted: three roles – Requester, Technician, Supervisor. The unit head does not use the system. |
| H2 | Ticket visibility | Not asked |
| H3 | Affected non-users | Not asked |

### I. Quality expectations

| # | Question | Answer / notes |
| --- | --- | --- |
| I1 ★ | Peak simultaneous users | Accepted: **50 simultaneous users**; the ticket list must load in **under 500 ms with 1,000 tickets**. |
| I2–I4 | Other quality questions | Not asked |

### J. Priorities and scope

| # | Question | Answer / notes |
| --- | --- | --- |
| J1 ★ | Top three features by 1 January | Accepted: ticket creation, status workflow, assignment. |
| J2 | Notifications, attachments, diagnosis | Not asked; remain deferred as in the proposal. |
| J3 | Anything wrong in the proposal? | Not asked |

### K. Closing

Not asked.

## Findings

- The client accepted all team proposals for the starred questions in C–J without changes.
- Priority is controlled by the supervisor only. This resolves the role card's conflict "everyone says their request is urgent".
- Two resource and timing rules were agreed: at most 5 open tickets per technician, and response targets of 4 / 24 / 72 hours.
- Escalation when a deadline is missed was **not** requested; overdue tickets are only displayed.

## Requirement candidates

| ID | Candidate statement | Source |
| --- | --- | --- |
| RC-01 | Tickets have one of four categories chosen by the requester | C1, B3 |
| RC-02 | Only the supervisor sets or changes priority (Low, Medium, High) | C2, C3 |
| RC-03 | The supervisor assigns tickets manually | D1 |
| RC-04 | A technician has at most 5 open tickets | D2 |
| RC-05 | Lifecycle New → Assigned → In Progress → Resolved → Closed; other changes rejected | E1, E5 |
| RC-06 | Only the assigned technician resolves, with a mandatory note | E2 |
| RC-07 | The requester may reopen a Resolved ticket at most twice; it returns to Assigned | E3 |
| RC-08 | The requester confirms closure or the supervisor closes a Resolved ticket | E4 |
| RC-09 | Response targets 4 / 24 / 72 calendar hours, response = assignment | F1–F3 |
| RC-10 | Overdue tickets are shown on the dashboard | F4, G1 |
| RC-11 | Dashboard: open, unassigned, overdue, open per technician | G1 |
| RC-12 | Roles: Requester, Technician, Supervisor | H1 |
| RC-13 | Ticket list under 500 ms with 1,000 tickets and 50 simultaneous users | I1 |

## Conflicts and ambiguities found

- **Urgency conflict (resolved):** requesters want their requests treated as urgent; technicians need realistic workloads. Decision: requesters cannot set priority; the supervisor decides (C2).
- **"Respond" was ambiguous** (first contact, assignment or resolution). Decision: response means assignment (F2).
- **Deadline basis was ambiguous** (business or calendar hours). Decision: calendar hours (F3).

## Decisions

- Scope for 1 January: ticket creation, status workflow and assignment are top priority (J1); deadlines and dashboard follow.
- Automatic closure, notifications, attachments and automatic diagnosis are deferred.

## Open questions and assumptions used until answered

OQ-02, OQ-03 and the second part of OQ-01 were answered in [session 02](interview-02.md) on 2026-12-28.

| ID | Question | Assumption we use for now | Owner |
| --- | --- | --- | --- |
| OQ-01 | How are problems reported today, and what are the biggest problems? (A1, A2) | As described in the role card: email, phone and walk-in; lost requests and duplicated work | Moaaz Alhamoud |
| OQ-02 | Who may create a ticket? (B1) | Any student or staff member with a Requester account | Moaaz Alhamoud |
| OQ-03 | Which ticket fields are required? (B2) | Title, description, category and location (room) are required; contact details come from the requester's account | Moaaz Alhamoud |
