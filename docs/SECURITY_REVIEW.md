# Security review scope

This demonstration applies JWT authentication and revocation, role and territory checks, consent checks, input validation, explicit CORS and bounded AI consultation. The quality workflow includes credential-script tests, a Gitleaks scan, Java static analysis, dependency audit, browser and authorization checks.

Earlier internal checks included unauthorized route rejection, security boundaries and container vulnerability scans. They are historical measurements, not a guarantee or independent signed security assessment.

Do not deploy with real records or use existing development secrets. Keep Swagger disabled for public deployments and individual AI context disabled. A separate production privacy and security assessment, distributed rate limiting, TLS and operational controls are required.

Report vulnerabilities privately as described in [SECURITY.md](../SECURITY.md).
