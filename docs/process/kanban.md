# Kanban Process

| | |
| --- | --- |
| Method | Kanban |
| Board | [Jira, project KAN](https://berzan669.atlassian.net/jira/software/projects/KAN/boards/1), opened on 2026-12-24 |
| Numbers in this document | Up to pull request 30, merged on 2026-12-31 at 16:02. Pull requests 22 and 24 were closed without a merge and are not counted |

## Why Kanban

The five members had different free hours, and the work arrived in small pieces with different sizes. Sprints with fixed dates did not fit into about two weeks. Kanban lets each member take the next card when there is time, and the limits show early where work is waiting.

## Work item and columns

One card is one result that can be reviewed and merged alone, for example one requirement, one defect or one document.

| Column | Limit | A card enters when | A card leaves when |
| --- | --- | --- | --- |
| To Do | – | the team knows that it is needed | acceptance criteria are written |
| Ready | – | acceptance criteria are clear and nothing blocks the work | a member starts to work |
| In Progress | 3 | a member starts to work | the pull request is open |
| In Review | 2 | the pull request is open | another member approved it, CI is green and it is merged |
| Done | – | the Definition of Done is met | – |

**Rules**

- The member who does the work moves the card at the moment when the work changes (changed on 30 December, see [smaller change](#smaller-change)).
- A blocked card stays in its column, and a comment on the card says what it waits for.
- The history of a card is not corrected afterwards. A skipped step stays visible.

## Definition of Done

1. The acceptance criteria are met.
2. Tests exist and all tests pass. Rules of the domain are developed test-first.
3. Another member approved the pull request.
4. CI is green.
5. Requirements, TDD index and other affected documents are updated.
6. No known critical defect blocks the use.

## Metrics

**Measurement.** The cycle time begins with the first commit of a pull request and ends with its merge. The review wait begins when the pull request is opened and ends with the first review by another member. The team uses Git and GitHub dates instead of the board, because the board was opened after the first work and some cards skipped a column. Time before the first commit is therefore not included.

All values are in [flow-metrics.csv](flow-metrics.csv), created with `python3 scripts/flow-metrics.py 30`, where 30 is the last pull request that is counted.

| Metric | Pull requests 1–7 (22–27 December) | Pull requests 8–21 (27–29 December) | Pull requests 23–30 (30–31 December) | All |
| --- | --- | --- | --- | --- |
| Cycle time, median | 12.6 h | 1.4 h | 0.8 h | 1.4 h |
| Cycle time, maximum | 47.8 h | 86.9 h (UML models, first draft on 25 December) | 25.8 h | 86.9 h |
| Review wait, median | 8.2 h | 1.1 h | 0.4 h | 1.0 h |
| Review wait, maximum | 24.9 h | 17.7 h | 11.8 h | 24.9 h |

| Throughput | 22 Dec | 23 Dec | 24 Dec | 25 Dec | 26 Dec | 27 Dec | 28 Dec | 29 Dec | 30 Dec | 31 Dec (until 16:02) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Merged pull requests | 1 | 1 | 0 | 4 | 0 | 4 | 8 | 3 | 5 | 2 |

**Work in progress.** Usually one or two pull requests were open at the same time. On 28 December from 14:23 to 16:09 three pull requests (11, 13 and 14) waited for review at the same time. This broke the limit of 2. The reason was that all three waited for the same reviewer. They were reviewed one after another on the same afternoon.

**Work item age.** The age of an unfinished item is counted from its first commit, like the cycle time. The oldest item was the UML work: its first commit was made on 25 December, it waited while the code changed, and it was merged on 28 December. On 29 December at 03:27 no card was in progress or in review.

## Bottleneck

The bottleneck was the review, not the development. For pull requests 1 and 7 the change was ready after a few minutes, but the first review came after 22.8 and 24.9 hours. The cards named a fixed reviewer, but this member often had no time when the pull request was opened, and nobody took over. Pull request 3 was planned for Abdulatif and reviewed by Ali Berkay; pull request 7 was planned for Moaaz and reviewed by Abdulatif one day later. New work was built on branches that were not merged yet, which caused merge conflicts.

## Improvements

### 1. Ask the reviewer who has time now

| | |
| --- | --- |
| Problem | Pull requests waited for their planned reviewer, 1 and 7 for about one day |
| Change | Since 27 December the author asks directly for a member who has time now, instead of waiting for the member on the card. On 29 December the team recorded slow reviews as risk R-04 in the [risk register](risk-register.md) |
| Result | The median review wait fell from 8.2 to 1.1 hours. In the last seven pull requests (15–21) the longest wait was 1.5 hours. In the pull requests 23–30 the median was 0.4 hours |
| Limits of this result | The numbers are small. On 28 December the members also sat together, which made fast reviews easier. Pull request 11 still waited 17.7 hours over night, and pull request 29 waited 11.8 hours |

### 2. CI stops files with merge conflict markers

| | |
| --- | --- |
| Problem | A commit in pull request 4 contained conflict markers, and CI was green (defect [D-03](../defects/defect-log.md)) |
| Change | Since pull request 10 the first CI step rejects such files |
| Result | One of the first seven pull requests had this problem, none of the next 21 |

### Smaller change

- Since 25 December the rule is that the member who does the work moves the card. Before, one member moved several cards afterwards. The rule was not always followed (see below). On 30 December Berzan Geçit took over the moves of all cards for the last days, so that the board is correct at the delivery.

## What did not work well

- The board was opened on 24 December, eight days after the start. Earlier work was added with its real dates and is marked on the cards.
- At least ten cards skipped In Progress, In Review or both: KAN-10, KAN-11, KAN-13, KAN-14, KAN-21, KAN-22, KAN-23, KAN-24, KAN-29 and KAN-35. The rule was known, but it was forgotten when several cards moved on the same evening.
- On 30 December three cards were in In Review for a short time, one more than the limit. KAN-27 had stayed there after its merge.
- Pull request 6 was merged after three minutes without a review. This broke our own rule ORG-01.
- Most commits come from one member. The other members took one development card each and one or more cards for tests, reviews or documents.
- The team had no fixed meeting for improvements. The changes above came from concrete problems.
