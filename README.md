# ReviewTrace

Collaborative investigation and explainable anomaly detection for synthetic financial transactions.

ReviewTrace connects transaction ingestion, statistical and behavioral rules, analyst collaboration and workspace analytics in a full-stack Java/React application. It is a portfolio demonstration, not a production fraud detection service.

## Quick start

Requires Docker with Compose, Git, Bash and OpenSSL. From the repository root:

```sh
bash scripts/release.sh up --build -d --wait
```

Open http://127.0.0.1:8090. Register an account, create a workspace, import `demo/transactions.csv`, run analysis, open a finding and create an investigation. Assign it to a reviewer or administrator, add comments, and progress through the investigation lifecycle. See [deployment guide](docs/deployment.md).

## Features

- Session authentication, CSRF protection and workspace roles (administrator, reviewer, viewer).
- CSV validation, duplicate prevention, pagination and filtering.
- Seven explainable anomaly rules with chronological, account/currency-specific baselines.
- Investigation assignment, priorities, lifecycle, comments and audit history.
- Optimistic locking with HTTP 409 conflict handling.
- Workspace analytics with currency-specific totals and severity/status distributions.

## Architecture

```mermaid
flowchart LR
  Browser --> Nginx[React UI / Nginx]
  Nginx --> API[Spring Boot REST API]
  API --> DB[(PostgreSQL)]
```

Java 21, Spring Boot, Spring Security, JDBC, PostgreSQL 17, Flyway, React, TypeScript, Vite, Maven and Docker Compose. See [release architecture](docs/release-architecture.md), [API](docs/api.md) and [specification](docs/specification.md).

## Engineering evaluation

| Metric | Verified local development result |
|---|---:|
| HTTP acceptance checks | 174 passed |
| JUnit / frontend tests | 7 / 4 passed |
| Mathematical assertions | 10 passed |
| Concurrent update trials | 10/10 passed |
| API latency samples | 250 |
| Analytics p95 | 16.93 ms |
| Transaction query p95 | 8.53 ms |
| 5,000-row import | 433.04 ms |
| 5,000-row analysis | 50.36 ms |

Synthetic detection evaluation: 100% recall, 18.80% precision, 31.65% F1 on 5,000 transactions with 50 injected amount anomalies. These are not real-world fraud metrics. See [engineering evaluation](docs/m8.md) for methodology, security scans and limitations.

## Development and testing

The original `docker-compose.yml` and backend scripts remain available for local development. Configure `.env` using `.env.example`, with a random password. Run `bash scripts/test-backend.sh` and `bash scripts/run-backend.sh`; in another terminal run `cd frontend && npm ci && npm run dev`. Run `npm test` and `npm run build` in the frontend directory.

For packaged deployment verification run `python3 scripts/check-release.py` while the release stack is running. It creates synthetic accounts and records and reruns M8 through Nginx.

## Limitations

Local HTTP deployment only; no public hosting or production security claims. Synthetic data only. Fixed detection thresholds require calibration; audit history is not tamper-proof. Benchmarks are local, not sustained load tests. Automated frontend tests are not full browser end-to-end tests.

Milestone history: [M2](docs/m2.md), [M3](docs/m3.md), [M4](docs/m4.md), [M5](docs/m5.md), [M6](docs/m6.md), [M7](docs/m7.md), [M8](docs/m8.md).

## Application Screenshots

### Workspace Analytics

![Analytics dashboard](docs/screenshots/dashboard.png)

### Transaction Management

![Transaction management](docs/screenshots/transactions.png)

### Explainable Anomaly Detection

![Anomaly findings](docs/screenshots/findings.png)

### Collaborative Investigations

![Investigation management](docs/screenshots/investigation.png)

### Audit History

![Investigation audit history](docs/screenshots/audit-history.png)

## Release validation

ReviewTrace v1.0.0 includes a containerized local deployment,
collaborative investigation workflows and explainable
transaction anomaly detection.

- 174 HTTP regression checks passed.
- 10/10 concurrent update tests passed.
- 5,000 synthetic transactions imported in 522.05 ms.
- Anomaly analysis completed in 79.28 ms.
- All five local API performance targets passed.
- Zero high or critical findings in the final runtime image scans.

See the [release evaluation](docs/m9.md) and
[security assessment](docs/security.md) for methodology,
results and limitations.
