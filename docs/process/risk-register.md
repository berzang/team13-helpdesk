# Risk Register

This list shows what can go wrong before the delivery on 1 January 2027 and what we do about it. The team decided the values and the owners together.

| Value | Likelihood | Impact |
| --- | --- | --- |
| Low | We do not expect it | Little damage |
| Medium | It can happen | Annoying, but we can repair it before the delivery |
| High | It will probably happen | Serious effect on the delivery or the grade |

| ID | Risk | Likelihood | Impact | Mitigation | Owner | Status |
| --- | --- | --- | --- | --- | --- | --- |
| R-01 | The [usability test](../testing/usability-test.md) with 5 students outside the team is not finished in time, because it is hard to find 5 students | Medium | Medium | Find the 5 participants now and do the test before the last day | Berzan Geçit | Open |
| R-02 | A late change breaks something that works | Medium | Medium | No new features from 31 December, only fixes. No merge without a green CI run | Berzan Geçit | Open |
| R-03 | The release or the way back to an earlier version fails, because we never tried a release and a rollback | Medium | Medium | Make the first release before the delivery and try the rollback once | Moaaz Alhamoud | Open |
| R-04 | A pull request waits too long for a review. This already happened: [PR #1](https://github.com/berzang/team13-helpdesk/pull/1) and [PR #7](https://github.com/berzang/team13-helpdesk/pull/7) waited about one day | Medium | Medium | Name a reviewer when the pull request is opened | Abdulatif Favaz | Open |
| R-05 | The web page has a defect that nobody noticed, because there is no automated browser test | Medium | Medium | Go through the first steps in the README by hand before the delivery | Berzan Geçit | Open |
| R-06 | Docker is not installed or not running on the teacher's computer | Medium | Medium | Point to the start with Java 21 in the README and have a prepared computer at the presentation, if there is one | Berzan Geçit | Open |
| R-07 | The teacher cannot open the repository, because it is private | Medium | High | Make the repository public before the delivery | Berzan Geçit | Open |
| R-08 | The start fails because port 8080 is in use or `.env` is missing | Low | Low | Test the quick start in the README on a computer that never ran the project | Abdulatif Favaz | Open |

## Reviews

**Next review:** 2026-12-30

### 2026-12-29

This register was written on this date. No risk register existed before.

**Present:** Berzan Geçit, Ali Berkay Eren, Abdulatif Favaz, Moaaz Alhamoud, Mert Erten

**The two highest risks and our decisions**

- **R-07, the teacher cannot open the repository:** we make the repository public.
- **R-02, a late change breaks something:** from 31 December we add no new features and only fix defects. We merge only when CI is green.

R-01 to R-06 have the same values. The team chose R-02 as the second highest risk.

**Changed after the review of [PR #20](https://github.com/berzang/team13-helpdesk/pull/20):** The likelihood of R-01 is Medium instead of Low. The risk about the release and the rollback was added as R-03. It replaces the risk of merge conflicts, which was Low in both values and is covered by the check in CI (defect [D-03](../defects/defect-log.md)).
