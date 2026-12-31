# Usability Test (NFR-02)

| | |
| --- | --- |
| Requirement | [NFR-02](../requirements/requirements.md#non-functional-requirements): at least 4 of 5 participants submit a valid ticket within 2 minutes, at the first attempt and without help |
| Result | **Passed** on 2026-12-31: 4 of 5 participants met all conditions. The fifth one also finished the task, but the time was not measured |
| Tested version | Same program code as release `v1.0.1`, started with Java on a laptop |
| Participants | 5 students outside the team who have never seen the system |
| Environment | Web page on a computer or phone; browser and device are recorded for each participant |

## Preparation

1. Start the system and log in as `student@helpdesk.test`. The participant does not log in, because the test is about reporting a problem.
2. The page with the form **Report a problem** is open. The form is empty.
3. The participant gets a number (P1 to P5). No names and no other personal data are recorded.

## Task

The team member reads this sentence aloud, in the language of the participant, and then says nothing:

> The projector in room B204 does not turn on. Please report this problem.

## Rules

- The time starts when the sentence is finished and stops when the page shows "Your problem was reported".
- **Pass:** a ticket was created within 120 seconds, at the first press of **Send report**, without help.
- **Fail:** more time, an error message after pressing **Send report**, or a question that the team member had to answer.
- A failed test is recorded in the same way as a passed test. Nobody is tested twice.
- After the task, the participant answers one question: "What was unclear?"

## Results

| Participant | Date | Device and browser | Seconds | First attempt | Help needed | Result | What was unclear? |
| --- | --- | --- | --- | --- | --- | --- | --- |
| P1 | 2026-12-31 | Laptop, Chrome | not measured | yes | no | Task done, time unknown | Nothing, "it was quite clear" |
| P2 | 2026-12-31 | Laptop, Chrome | less than 117 | yes | no | **Pass** | "I wondered whether a projector belongs to Hardware" |
| P3 | 2026-12-31 | Laptop, Firefox | 39 | yes | no | **Pass** | Nothing |
| P4 | 2026-12-31 | Laptop, Chrome | 28 | yes | no | **Pass** | "I thought about the category of a projector, Hardware seemed most logical" |
| P5 | 2026-12-31 | Laptop, Chrome | 26 | yes | no | **Pass** | "The category of a projector" |

The comments are translated from Turkish. Berzan Geçit carried out the test.

**Mistake in the measurement.** For P1 and P2 the clock was started after the ticket had been sent, so our script wrote 0 seconds. This value is wrong and is not used. For P2 there is an upper limit: the results of P1 and P2 were saved at 18:41:48 and 18:43:44, and the 117 seconds between them include the start of the system, the login, the task and the questions. For P1 there is no such limit. After this, the script was changed: it now notices when a ticket already exists before the clock starts.

**Conclusion:** NFR-02 is met with exactly the necessary number: P2, P3, P4 and P5 reported the problem in less than 2 minutes, at the first attempt and without help. P1 is not counted as passed, because the time is unknown.

**Finding:** Three of the five participants (P2, P4 and P5) named the category as the point where they had to think. All of them chose Hardware, but the page does not explain what belongs to a category. For the next version we suggest examples next to each category, for example "Hardware (projector, printer)". It was not changed now, because no new functions are added on the last day (risk R-02).

## Limits of this test

- Five participants show problems, but they are not a statistical proof.
- All five used the same kind of device, a laptop. Nobody tested a phone.
- The team member logged in, so the login was not tested.
- Only reporting a problem was tested, not the work of a technician or a supervisor.
