# API
Implemented candidate: GET /api/v1/health returns application and UP (200) or DOWN (503). GET /actuator/health provides framework health. Both local only; no credentials or database details returned.

Planned under /api/v1: /auth/register, /auth/login, /auth/logout, /auth/me; /workspaces and /workspaces/{id}/members; workspace-scoped /imports, /transactions, /detection-runs, /findings, /investigations, /dashboard and /audit-events. Investigation subresources: assign, transition, comments. Business endpoints require authorization. Expected errors: 400 validation, 401 unauthenticated, 403 forbidden, 404 missing, 409 conflict, 413 upload limit.
