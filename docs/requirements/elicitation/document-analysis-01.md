# Elicitation 01 – Document Analysis: Help Desk Practice

| | |
| --- | --- |
| Technique | Document analysis (complements interview 01) |
| Date | 2026-12-16 |
| Analysts | Berzan Geçit, with AI assistance for searching and summarizing (see AI usage log) |
| Sources | Public IT service desk pages of universities and help desk product documentation, listed at the end. Every source was opened and read. |
| Purpose | Learn how real university help desks handle priority, deadlines, ticket statuses, reopening and assignment, so that the simulated client and the team can make informed decisions in interview 01. |

The findings describe what other organizations do. They are **not** requirements of our system. Requirement candidates below must be confirmed, changed or rejected by the client in interview 01.

## Findings

### DA-1 Priority is derived from impact and urgency

- ITIL practice combines **impact** (how much of the organization is disrupted) and **urgency** (how quickly harm grows) into one priority. A common 3×3 matrix gives P1 for high impact and high urgency, down to P5 for low impact and low urgency. [InvGate]
- Cornell IT uses an impact × urgency matrix with four levels: Emergency, High, Medium, Low. Impact ranges from "Life or Safety" to one individual with reduced productivity. [Cornell]
- Service desk agents usually classify tickets at intake; escalations to the top priority need a lead's approval. [InvGate]

### DA-2 Response and resolution targets per priority

| Organization | Levels | Targets |
| --- | --- | --- |
| Western University | Urgent, Standard, Scheduled, … | Urgent: respond 10 minutes, resolve 4 hours. Standard: respond 10 hours, resolve 20 hours. [Western] |
| University of Colorado Boulder (I&R IT) | Emergency, Urgent, Standard, Best Effort | Emergency: response within 1 hour. Urgent: response within 1 business hour. Standard: response within 1 business day, most resolved within 5 business days. Best Effort: response usually within 2 business days. [CU Boulder] |
| University of Washington IT | Priority 3 Urgent, 4 Elevated, 5 Standard | Response: 3 business hours, 6 business hours, 1 business day. Target: at least 80% of requests answered on time. [UW] |

Observations:
- Most organizations separate **response** (first contact) from **resolution**.
- Targets are usually counted in **business hours** only. Western defines them as 7:30–17:30, Monday–Friday, excluding holidays. [Western]
- Performance is reported as the **percentage of tickets meeting the target**, not as "all tickets on time". [UW]

### DA-3 Ticket statuses

Zendesk's standard lifecycle [Zendesk]:

| Status | Meaning |
| --- | --- |
| New | No action taken yet; a ticket can never return to New |
| Open | Assigned and waiting for agent action |
| Pending | Waiting for information from the requester |
| On-hold | Waiting for a third party (optional) |
| Solved | The agent has submitted a solution |
| Closed | Closed by the system; cannot be set manually |

### DA-4 Reopening and closing resolved tickets

- Zendesk: a new comment from the requester on a **Solved** ticket reopens it and assigns it back to the agent who solved it. Tickets close automatically **4 days** after being solved. A reply to a **Closed** ticket creates a new follow-up ticket linked to the original. [Zendesk]
- University of Wisconsin: an incident can be reopened **only from Resolved**; it closes automatically after **10 business days** in Resolved; once closed it **cannot be reopened**. [Wisconsin]
- Ohio University: resolved tickets that follow the standard workflow close automatically after **seven days**. [Ohio]
- None of the sources sets a **maximum number of reopenings**. A reopen limit would be a decision specific to our client.

### DA-5 Assignment of tickets to technicians

ManageEngine describes three common models [ManageEngine]:
- **Round robin:** tickets are spread equally among available technicians.
- **Load balancing:** the technician with the lowest current workload receives the ticket.
- **Business rules:** tickets matching criteria such as category or priority go to a specific technician or group.

## Requirement candidates to confirm in interview 01

| ID | Candidate | Based on |
| --- | --- | --- |
| DC-01 | Priority is derived from impact and urgency, or set directly by staff | DA-1 |
| DC-02 | Each priority has a response target and a resolution target | DA-2 |
| DC-03 | Deadlines are counted in business hours | DA-2 |
| DC-04 | The dashboard shows the percentage of tickets meeting their target | DA-2 |
| DC-05 | A requester can reopen a ticket only while it is Resolved; Closed tickets cannot be reopened | DA-4 |
| DC-06 | Resolved tickets close automatically after a fixed waiting period | DA-4 |
| DC-07 | A limit on the number of reopenings (no source found; client decision) | DA-4 |
| DC-08 | Tickets are assigned manually by the supervisor, or automatically by round robin or load balancing | DA-5 |

## Sources

| Key | Page | Organization |
| --- | --- | --- |
| InvGate | [ITIL Priority Matrix: Impact x Urgency Table, P1 to P5 SLAs and Examples](https://blog.invgate.com/itil-priority-matrix) | InvGate |
| Cornell | [Priority](https://tdx.cornell.edu/TDClient/189/Portal/KB/ArticleDet?ID=7707) | Cornell University IT |
| Western | [IT Service Level Agreements (SLAs)](https://support.westernu.edu/TDClient/1848/Portal/KB/Article/96951/IT-Service-Level-Agreements-SLAs) | Western University of Health Sciences |
| CU Boulder | [I&R IT Service Response Times, explained](https://www.colorado.edu/fm/2025/04/21/ir-it-service-response-times-explained) | University of Colorado Boulder |
| UW | [Operational Metrics – Information Technology](https://it.uw.edu/?p=177668) | University of Washington |
| Zendesk | [About the ticket lifecycle and ticket statuses](https://support.zendesk.com/hc/en-us/articles/8263915942938-About-the-ticket-lifecycle-and-ticket-statuses) | Zendesk |
| Wisconsin | [WiscIT – Reopening an Incident](https://kb.wisc.edu/wiscit/164383) | University of Wisconsin–Madison |
| Ohio | [TDX ticket automatic closure clarified](https://www.ohio.edu/oit/initiatives/completed/teamdynamix/automatic-ticket-closure) | Ohio University |
| ManageEngine | [Automated ticket routing & Round robin ticket assignment](https://www.manageengine.com/products/service-desk/help-desk-load-balancing.html) | ManageEngine |

Sources accessed on 2026-12-16.
