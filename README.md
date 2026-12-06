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
