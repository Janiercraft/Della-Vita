# Quality gates and verification scope

This is a portfolio release candidate. A mobile drawer initial-focus assertion failed in the source CI. This candidate replaces a fixed focus delay with a bounded animation-frame retry and checks repeated openings under both motion preferences. Local validation passed; public CI must independently confirm the fix.

| Check | Observed local result |
|---|---|
| Maven verify | 104 detected: 99 passed, 5 optional skipped, 0 failed or errored |
| JaCoCo | 77.16% lines, 62% branches; configured thresholds passed |
| SpotBugs | 208 classes analyzed, 0 findings |
| Frontend | Clean npm installation; 13/13 unit tests; lint and build passed |
| npm audit | High-severity threshold passed, including production-only audit |
| Authenticated browser | 6/6 suites passed; keyboard, accessibility, portfolio flows, humanitarian flows, boundaries and DAST |
| Authorization checks | 19/19 security boundaries passed; 85 unauthorized routes verified |
| Demonstration startup | Isolated Compose build, PostgreSQL, API health UP, frontend HTTP 200 and keyboard smoke passed |
| Repository safety | Export scanned with Gitleaks; no leaks detected |
| Public CI | Check the workflow status on GitHub |

Local browser validation used installed Chrome and Node 25; CI uses its configured Node 24 environment. Local results do not replace remote verification or represent an independent security certification.

The default workflow runs without a real Gemini key. Provider and advanced load checks are opt-in, with authorized credentials and synthetic data only. See [static analysis](STATIC_ANALYSIS.md) and [accessibility review](ACCESSIBILITY_REVIEW.md).

Independent signed security review, human screen-reader acceptance, prolonged mixed-traffic validation and secure public deployment remain outside verified scope. Do not label a release stable while a required check is failing or unverified.
