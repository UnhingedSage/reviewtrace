# ReviewTrace
Collaborative investigation and anomaly detection platform for synthetic financial transactions.

## Status

M2 complete: verified backend foundation, authentication and workspace management. Six regression tests and 31 HTTP security checks passed. Transaction ingestion, anomaly detection, investigations and frontend development remain planned.

## Local development
Requires Java 21, Docker Compose and the Maven wrapper. Copy `.env.example` to `.env` on a fresh installation and replace the placeholder password with a random hexadecimal value before starting the database. Never commit `.env`. Existing database volumes retain their original credentials.

From the repository root:
```sh
bash scripts/test-backend.sh
bash scripts/run-backend.sh
```
In a second terminal: `curl -i http://127.0.0.1:8080/api/v1/health`.
Stop the backend with Ctrl+C and the database with `docker compose stop`.

The tests use the local development PostgreSQL database and apply migrations; they do not insert business records. Do not point them at production. The application is localhost-only and has no authentication yet. Use synthetic data only.

See [specification](docs/specification.md), [architecture](docs/architecture.md), [database](docs/database.md), [API](docs/api.md) and [roadmap](docs/roadmap.md).

## Milestone 3 — Transaction Ingestion

Implemented and verified on December 5, 2026.

- CSV ingestion with record-level validation and rejection reports.
- Financial amounts represented using BigDecimal.
- Workspace-scoped duplicate prevention.
- Transactional rollback for malformed CSV files.
- Role-based import authorization and workspace isolation.
- Paginated transaction retrieval, filtering and sorting.
- Reproducible synthetic transaction generation.

### Verification

| Metric | Result |
|---|---|
| JUnit regression tests | 6 passed |
| M2 HTTP checks | 31 passed |
| M3 HTTP checks | 39 passed |
| Synthetic transactions imported | 5,000 |
| Local import duration | 0.425 seconds |
| Approximate throughput | 11,765 transactions/second |

Performance figures represent a single local benchmark
using synthetic data, not production guarantees.

Next milestone: Explainable anomaly detection.

## Milestone 4 — Explainable Anomaly Detection

Implemented and verified on December 5, 2026.

### Features

- Seven statistical and behavioral anomaly detection rules.
- Account-specific and currency-specific historical baselines.
- Chronological analysis with temporal leakage prevention.
- Explainable numerical evidence and heuristic severity scoring.
- Workspace-scoped authorization and finding deduplication.
- Deterministic synthetic evaluation and performance benchmarking.

### Verified Results

| Metric | Result |
|---|---|
| Detection algorithms | 7 |
| Mathematical checks | 10 passed |
| JUnit tests | 7 passed |
| Synthetic evaluation size | 5,000 |
| Precision | 18.80% |
| Recall | 100.00% |
| F1-score | 31.65% |
| Standalone detection time | 0.0664 seconds |
| Database-backed analysis time | 0.1305 seconds |
| Duplicate findings on repeated analysis | 0 |
| Cross-workspace findings | 0 |

### Evaluation Limitations

The evaluation uses synthetic transactions with injected amount
anomalies. Legitimate behavioral changes may generate findings.
Risk scores are heuristic indicators, not fraud probabilities.
Performance measurements represent local benchmarks.

The V1 baseline is preserved for future optimization.

Next milestone: Collaborative investigation management.

## Milestone 5 — Collaborative Investigation Management

### Implemented Features

- Investigation creation from flagged transactions.
- Case assignment and priority management.
- Validated investigation lifecycle transitions.
- Collaborative comments and resolution documentation.
- Optimistic locking and stale-update rejection.
- Case reopening with historical evidence preservation.
- Transactional investigation audit history.
- Workspace-scoped authorization and database constraints.
- Investigation filtering and pagination.

### Verified Results

| Metric | Result |
|---|---|
| M5 HTTP acceptance checks | 52 passed |
| Combined M2-M5 HTTP checks | 152 passed |
| JUnit regression tests | 7 passed |
| Mathematical assertions | 10 passed |
| Database migrations | 4 successful |
| Investigation audit events | 8 verified |
| Duplicate investigations | 0 |
| Cross-workspace investigations | 0 |
| Post-M5 5,000-row ingestion | 0.498 seconds |

### Limitations

Optimistic locking has been verified through stale-version
rejection. Simultaneous-request stress testing remains pending.
Audit history is application-level append-only, not tamper-proof.

Next milestone: React and TypeScript frontend.

## Milestone 6 — Interactive Frontend

### Implemented Features

- React and TypeScript frontend.
- Session-based authentication and CSRF integration.
- Workspace navigation and management.
- Transaction ingestion and browsing.
- Explainable anomaly findings.
- Complete investigation lifecycle.
- Assignment and priority management.
- Collaborative discussion and activity history.
- Workspace membership interface.
- Explicit workspace routing.

### Verified Results

| Metric | Result |
|---|---|
| Frontend automated tests | 4/4 passed |
| Backend HTTP acceptance checks (M2-M5) | 152 passed |
| Backend JUnit regression tests | 7 passed |
| TypeScript compilation | Passed |
| Production build | Passed |
| Production build duration | 712 ms |
| Compressed JavaScript bundle | 88.92 KB |
| Transactions analyzed through UI | 5,000 |
| Findings generated | 15 |
| Complete investigation lifecycle | Passed |
| Investigation audit events | 8 |
| Final investigation version | 6 |

### Known Limitations

Navigation stability improved following explicit routing changes.
Extended browser stability testing remains pending.
Frontend membership creation has not been manually verified.
Responsive layout and audit presentation require refinement.
Automated frontend tests cover API contracts rather than full
browser workflows.

Next milestone: Advanced analytics and visual refinement.

## Milestone 7 — Workspace Analytics and Collaboration

### Implemented Features

- Workspace-wide analytics dashboard.
- Distinct flagged transaction counting.
- Finding severity distribution.
- Investigation status distribution.
- Daily transaction activity.
- Currency-specific transaction volume.
- Email-based workspace membership.
- Workspace-scoped analytics authorization.
- Improved dashboard layout.

### Verified Results

| Metric | Result |
|---|---|
| M7 HTTP acceptance checks | 22 passed |
| Backend JUnit tests | 7 passed |
| Mathematical detection checks | 10 passed |
| Frontend automated tests | 4 passed |
| Database migrations | 4 validated |
| Production build | Passed |
| Production build duration | 749 ms |
| Compressed JavaScript bundle | 89.30 KB |
| Dashboard demonstration transactions | 5,000 |
| Findings | 15 |
| Distinct flagged transactions | 14 |
| Investigations | 2 |
| Synthetic transaction volume | CAD 5,018,527.31 |

### Known Limitations

Analytics use synthetic financial data.
Risk scores are heuristic indicators, not fraud probabilities.
Production-scale performance remains to be evaluated.
Responsive layout requires additional testing.

Next milestone: Comprehensive evaluation and security testing.

## Engineering Evaluation

ReviewTrace has been evaluated through functional regression,
mathematical correctness, database integrity, dependency
security and concurrent modification testing.

| Metric | Result |
|---|---:|
| HTTP acceptance checks | 174 passed |
| Backend automated tests | 7 passed |
| Frontend automated tests | 4 passed |
| Mathematical assertions | 10 passed |
| Concurrent update trials | 10/10 passed |
| API benchmark requests | 250 |
| Analytics p95 latency | 16.93 ms |
| Transaction query p95 latency | 8.53 ms |
| 5,000-transaction ingestion | 433.04 ms |
| 5,000-transaction analysis | 50.36 ms |
| Known dependency advisory matches | 0 at scan time |

Results were obtained in a local development environment
using synthetic financial data.

See [M8 Engineering Evaluation](docs/m8.md) for methodology,
detection metrics, reproduction instructions and limitations.
