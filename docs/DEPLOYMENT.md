# Deployment notes

The monorepo supports independent build roots. Frontend: Frontend/, npm ci --ignore-scripts followed by npm run build, output dist/. Set VITE_API_URL to the HTTPS API base URL. A static host such as Vercel can serve the SPA; routing currently uses URL hashes.

Backend: Backend/, Dockerfile. The Render-specific Spring profile uses DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD and PORT (default 10000). Verify configuration, database TLS, explicit allowed origin, JWT secret and initial administrator credentials before deployment. Disable Swagger and OpenAPI in public environments. Use a dedicated synthetic PostgreSQL instance, never the ordinary development database.

Do not set a real Gemini key for anonymous demo users; omit it until usage, quotas and permissions are reviewed. The API must remain authenticated. Restrict or disable administrative operations for public demonstrations. Configure HTTPS, backup and monitoring separately. Free-tier limits and service availability must be verified before provisioning; no deployment is claimed here.

As a no-cost alternative, use the local Docker-based installation and reviewed screenshots in the README.
