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
