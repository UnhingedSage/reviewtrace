# Release architecture

The browser uses a same-origin React interface served by Nginx. Nginx forwards `/api/` unchanged to Spring Boot on the private Compose network. Session cookies and CSRF headers are handled by the existing API client. Spring Boot uses parameterized JDBC queries and Flyway migrations against PostgreSQL. Only the frontend port is published to the host.

## Modules

Authentication establishes sessions; workspace authorization enforces membership roles. Ingestion validates CSV rows and records import batches. Detection analyzes chronological account/currency histories and stores explainable findings. Investigations coordinate case ownership, versioned updates, comments and audit events. Analytics aggregates workspace records.

## Data relationships

Users and workspaces are connected through workspace_members. Workspaces own import_batches and transactions; transactions reference their import batch. Findings reference transactions within the workspace. Investigations reference flagged transactions and workspace members for assignment. Investigation comments and events reference investigations. Unique constraints prevent duplicate transaction identifiers and findings; workspace-scoped foreign keys and service authorization protect boundaries. Version checks prevent stale investigation updates. See the authoritative SQL migrations V1–V4 under backend/src/main/resources/db/migration for exact constraints and indexes.

## Tradeoffs

A modular monolith avoids distributed coordination overhead. PostgreSQL transactions couple investigation updates and audit events. Same-origin proxying avoids cross-origin session complexity. Fixed heuristic rules favor interpretability over calibrated fraud probabilities. Local-only deployment deliberately avoids public hosting, TLS and operational scaling claims.
