# Static analysis

SpotBugs Maven plugin 4.9.8.2; Java 25; effort Max; threshold Low. The earlier compiled application (208 classes) was analyzed before the portfolio export. No filters, suppressions, or accepted findings are used.

| Revision | Findings | Analyzer errors | Missing classes |
|---|---:|---:|---:|
| Earlier analysis | 11 | 0 | 0 |
| Intermediate analysis | 4 | 0 | 0 |
| Historical final analysis | 0 | 0 | 0 |

The four previously reviewed findings were resolved at source level: the security configuration and authentication manager preserve causes while failing startup on configuration errors; the versioned principal uses composition, with symmetric identity equality and credential erasure; subscription registration guarantees cleanup in a finally block even when initialization fails. Tests exercise revision invalidation, equality, credential clearing, configuration failure and cleanup on exceptions and errors.

The final regression also covers rejection of invalid duplicate decisions, ambiguous beneficiary names, and authorization on idempotent replays and edits. The historical final analyzer report was empty; a fresh result is required for the portfolio candidate.

The CI gate now requires zero findings at every priority, no analyzer errors and no missing classes. It fails if a report is missing or empty of analyzed classes. This is full bytecode analysis within SpotBugs' ruleset, not a claim that the application is free of all defects.

Reproduce: `mvn -B verify com.github.spotbugs:spotbugs-maven-plugin:4.9.8.2:spotbugs -Dspotbugs.effort=Max -Dspotbugs.threshold=Low`, then `python3 qa/verify-spotbugs.py target/spotbugsXml.xml`.
