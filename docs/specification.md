# Specification (draft)
ReviewTrace imports synthetic financial transactions, flags explainable anomalies and supports collaborative human investigation. An anomaly is not proof of fraud.

Essential requirements: FR-01 authentication; FR-02 workspaces; FR-03 membership; FR-04 CSV import; FR-05 validation; FR-06 deduplication; FR-07 search/filter/pagination; FR-08 statistical detection; FR-09 rule detection; FR-10 explanations; FR-11 investigations; FR-12 assignments; FR-13 status transitions; FR-14 comments; FR-15 outcomes; FR-16 audit events; FR-17 dashboard; FR-18 role enforcement.
Secondary: FR-19 export; FR-20 configurable thresholds; FR-21 algorithm comparison. Stretch: FR-22 notifications; FR-23 Isolation Forest.

Roles are workspace-specific: ADMIN, REVIEWER, VIEWER. Enforce membership on every business endpoint. Use session cookies, CSRF protection and password hashing. Investigation lifecycle: OPEN → ASSIGNED → IN_REVIEW → RESOLVED → CLOSED; reopening requires permission and explanation. Use optimistic locking. No real banking connections or confidential data.

Detection candidates: Z-score, IQR, duplicate activity, velocity, geographic and merchant deviations, thresholds. Compare matching currencies and earlier records only; handle insufficient history and zero variance. Evaluate using seeded synthetic data and separate ground truth. Initial performance targets (unmeasured): 5,000 imports and analyses each under 10 seconds; paginated queries and updates under 300 ms; dashboard under 500 ms.
