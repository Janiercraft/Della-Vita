# Frontend · Della Vita

React 19.3.1, Vite 8, responsive views and PWA assets. Modules correspond to business workflows; shared API and authentication code resides in core/ and layout/components in shared/.

Prerequisites: Node.js 24, npm and the locally running backend. From this directory:

~~~powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
npm ci --ignore-scripts
npm run dev -- --host 127.0.0.1 --port 5173 --strictPort
~~~

Set VITE_API_URL before building. Do not store credentials in Vite environment variables (they are public at build time).

~~~powershell
npm test
npm run lint -- --deny-warnings
npm run build
npm audit --audit-level=high
~~~

Authenticated browser checks use Backend/compose.pruebas.yml + compose.browser.yml on port 18080 and Vite preview on 15173; build with VITE_API_URL=http://127.0.0.1:18080/api/v1. Install Chromium with npx playwright install chromium. Follow .github/workflows/quality.yml and use synthetic QA accounts only.

See [root README](../README.md) and [troubleshooting](../docs/TROUBLESHOOTING.md).
