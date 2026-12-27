# Requirement Change Log

Changes after the first baseline (version 1.0, 2026-12-17).

| Request ID | Date | Requester | Reason | Affected requirements | Impact | Decision | Implementation status |
| --- | --- | --- | --- | --- | --- | --- | --- |
| CR-00 | 2026-12-17 | Team | First baseline created from interview 01 and document analysis 01 | All | – | Baseline 1.0 | – |
| CR-01 | 2026-12-22 | Team (while writing task cards) | "Open tickets per technician" in SR-16 was ambiguous: it could include RESOLVED tickets | SR-16 | Wording only; aligns the dashboard with the workload limit of SR-06 | Clarified as ASSIGNED or IN_PROGRESS (version 1.1) | Implemented (`DashboardSummary`, `GET /api/dashboard`) |
