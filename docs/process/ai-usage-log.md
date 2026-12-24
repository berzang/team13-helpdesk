# AI Usage Log

The course allows generative AI if its purpose and adopted outputs are recorded, results are verified, and nothing is fabricated (meetings, commits, TDD failures, reviews, pipeline runs). Tool used: Claude (Anthropic).

| Date | Member | Purpose | Output adopted | Verification / corrections |
| --- | --- | --- | --- | --- |
| 2026-12-15 | Berzan Geçit | Understand the course guide; draft the project proposal | Proposal structure and first draft text | To be reviewed by the team before submission |
| 2026-12-16 | Berzan Geçit | Explain project setup; write the CI workflow | `.github/workflows/ci.yml` | Project created by Berzan on start.spring.io; CI run on GitHub was green |
| 2026-12-16 | Berzan Geçit | Draft interview 01 question list | `docs/requirements/elicitation/interview-01.md` | Questions reviewed by Berzan; answers will come only from the interview |
| 2026-12-16 | Berzan Geçit | Draft the simulated client role card | `docs/requirements/elicitation/simulated-client-profile.md` | Contains context and goals only, no interview answers |
| 2026-12-16 | Berzan Geçit | Search public sources and summarize help desk practice | `docs/requirements/elicitation/document-analysis-01.md`, `interview-01-option-sheet.md` | All cited pages were opened; figures quoted from the pages; options are not decisions |
| 2026-12-16 | Berzan Geçit | Suggest feasible team proposals for the starred interview questions | Team proposals presented to the client in interview 01 | Decisions were made by the client role-player in the interview; recorded as "accepted" |
| 2026-12-17 | Berzan Geçit | Write up interview 01 from the team's account; derive the requirements register v1 | `interview-01.md` (results), `requirements.md`, `change-log.md` | Unasked questions recorded as open questions with assumptions; register to be validated with the client |
| 2026-12-22 | Berzan Geçit | Write tests and code for TDD cycles 1–5 (SR-01, SR-03–SR-06, SR-08–SR-12) | Domain classes in `ticket/domain`, `user/domain` and their tests | Each RED output was checked to fail for the expected reason before the GREEN code; all outputs saved in `docs/tdd/`; every commit made by Berzan |
| 2026-12-22 | Berzan Geçit | Write the REST API layer (JPA, service, controller, security, error mapping, demo data) and integration tests | `ticket/application`, `ticket/persistence`, `ticket/web`, `user/persistence`, `config`, `common/web`, `TicketApiIntegrationTest` | 60 tests passed locally; 28 manual API calls against the running app returned the expected status codes |
| 2026-12-22 | Berzan Geçit | Manual API testing found defect D-01; write the regression test and the fix | Test `rejectsUnknownCategoryWithClearMessage`, handler for unreadable request bodies, `docs/defects/defect-log.md` | Test failed before the fix (`D-01-red.txt`) and passed after it (`D-01-green.txt`, 61/61) |
<<<<<<< HEAD
| 2026-12-24 | Ali Berkay Eren | Set up the project; write tests and code for the TDD cycle SR-18 | `TicketVisibilityTest`, `Ticket.isVisibleTo` | Tests failed before the code (`SR-18-red.txt`) and passed after it (`SR-18-green.txt`, 67/67); tests, code, commits and pull request were made with Claude Code on behalf of Ali Berkay |
| 2026-12-24 | Ali Berkay Eren | Explain PR #3 and suggest points for the review | Review comment about the missing checks for previous status and time in `statusHistoryIsStoredInDatabase`, using wording suggested by the AI | Ali Berkay decided to request changes |
=======
| 2026-12-22 | Moaaz Alhamoud | Explain PR #1 and suggest points for the review | Review comment about the 5-ticket limit in `reopen`, using wording suggested by the AI | Berzan confirmed on the pull request that this case was not intended |
| 2026-12-23 | Moaaz Alhamoud | Write tests and code for the TDD cycle SR-13 | `TicketHistoryTest`, `TicketApiIntegrationTest.statusHistoryIsStoredInDatabase`, `StatusChange`, history in `Ticket` | Tests failed before the code (`SR-13-red.txt`) and passed after it (`SR-13-green.txt`, 70/70); commits made by Moaaz |
| 2026-12-25 | Moaaz Alhamoud | Complete the SR-13 database test after the review of PR #3 | Checks for `from` and `at` in `TicketApiIntegrationTest.statusHistoryIsStoredInDatabase` | Gap found by the reviewer Ali Berkay; all 70 tests passed locally, no production code changed |
>>>>>>> origin/main
