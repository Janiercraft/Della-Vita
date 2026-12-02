# Troubleshooting

- Ports already used: do not stop unrelated services or reuse their database. Standard demo ports: 15432, 8080, 5173; browser QA uses 18080 and 15173.
- Missing database password or JWT secret: create local Backend/.env from .env.example and set unique local values.
- API unavailable: inspect Docker Compose service status and health before starting frontend. Flyway validates migrations.
- Login fails: verify configured local administrator and API URL. Existing accounts are not recreated by changing environment variables.
- Frontend cannot connect: confirm VITE_API_URL and exact allowed CORS origin; rebuild after configuration changes.
- Import problems: try the synthetic fixture first. Inspect mapping, document types, duplicate handling and pending rows without editing source files.
- Playwright browser missing: run npx playwright install chromium; CI uses npx playwright install --with-deps chromium.
- PowerShell script execution restricted: use npm.cmd instead of npm without changing machine execution policy.
- Gemini unavailable: leave GEMINI_API_KEY empty; non-AI workflows are independent. Never paste keys into logs or public issues.

For bug reports, provide reproduction using synthetic data and redacted output. Never include beneficiary records or credentials.
