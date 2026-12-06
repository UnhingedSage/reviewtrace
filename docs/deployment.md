# Local packaged deployment

Run `bash scripts/release.sh up --build -d --wait` from the repository root. The helper creates an ignored `.env.release` with a random password if absent. It uses the separate Compose project `reviewtrace-release` and volume `release_pgdata_alpine`; the development database is untouched. Keep the environment file while retaining the volume. Only Nginx is published, on loopback port 8090. No TLS is configured; do not expose this stack publicly.

Inspect status: `bash scripts/release.sh ps`. Logs: `bash scripts/release.sh logs --tail=100`. Stop: `bash scripts/release.sh down` (retains data). Do not use `down -v` unless intentionally deleting the release database.

Run `python3 scripts/check-release.py` to verify the static page, API proxy, authentication, import, analysis, concurrency and latency. Python 3 is optional for running the app, required for this test. If changing REVIEWTRACE_PORT in .env.release, pass the same value to the test via its environment.

## Manual demo

Register an administrator and a second account with synthetic addresses. Create a workspace, add the second account by email as reviewer, import `demo/transactions.csv` (5,000 rows, ten high-value injections), run analysis and inspect findings. Create an investigation, assign it, change priority, add a comment, resolve with notes, close and reopen. Check analytics and audit history. Sign out and verify protected pages require authentication. Capture screenshots with synthetic identities only.

Image tags are version-family tags, not immutable digests. Container builds and vulnerability scans must be verified on the target machine. No production deployment claim is made.
