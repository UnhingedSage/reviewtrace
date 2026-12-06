# Security Assessment

Assessment date: December 6, 2026.

## Application controls

- BCrypt password hashing.
- Session-based authentication and CSRF protection.
- Workspace-scoped role-based authorization.
- Parameterized database queries.
- Optimistic locking for concurrent investigation updates.
- Transactional investigation activity history.
- Localhost-only release frontend.
- Backend and database ports are not published.
- Generated local database credentials excluded from Git.
- Environment files restricted to owner-only access.

## Vulnerability remediation

Initial runtime image scans reported 113 high or critical
package-level vulnerability findings.

Remediation included:

- Updating Alpine packages in the Nginx runtime image.
- Switching PostgreSQL to an Alpine-based image.
- Updating PostgreSQL operating-system packages.
- Replacing the vulnerable bundled Gosu executable with
  Alpine's packaged su-exec utility.
- Verifying PostgreSQL runs as its non-root operating-system user.
- Testing the modified image with a separate database volume.

Final runtime image scans reported zero high or critical
findings using Trivy.

## Secret assessment

Gitleaks reported no detected secrets across the nine
commits present before the final release commit.

A working-directory scan detected an intentionally stored
local environment credential. The environment file is
excluded from Git and restricted to owner-only access.

## Data privacy

The demonstration uses synthetic financial transactions.
ReviewTrace is not intended to process real customer
financial information.

## Limitations

Automated scanning does not establish complete security.
The application has not undergone independent penetration
testing or regulatory compliance assessment.

Internet-facing deployment would require HTTPS, rate
limiting, stronger database privilege separation, operational
monitoring, backup policies and additional security testing.

Container tags and package repositories are mutable.
Future builds must be rescanned.

ReviewTrace is an educational portfolio application,
not a production financial crime detection system.
