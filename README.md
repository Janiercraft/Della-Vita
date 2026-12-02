# Della Vita

**Full-stack social and humanitarian program management · independent portfolio project**

[Español](README.es.md) · [Architecture](docs/ARCHITECTURE.md) · [API](docs/API.md) · [Quality](docs/QUALITY.md) · [Security](SECURITY.md)

[![Release v1.0.1](https://img.shields.io/badge/release-v1.0.1-0d9488)](https://github.com/Janiercraft/Della-Vita/releases/tag/v1.0.1) ![Java](https://img.shields.io/badge/Java-25-ED8B00) ![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F) ![React](https://img.shields.io/badge/React-19.3.1-61DAFB) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17.12-4169E1) ![Docker](https://img.shields.io/badge/Docker-Compose-2496ED) [![Quality gates](https://github.com/Janiercraft/Della-Vita/actions/workflows/quality.yml/badge.svg?branch=main)](https://github.com/Janiercraft/Della-Vita/actions/workflows/quality.yml)

**Status:** stable portfolio release [v1.0.1](https://github.com/Janiercraft/Della-Vita/releases/tag/v1.0.1), published on 2 December 2026. [Release CI](https://github.com/Janiercraft/Della-Vita/actions/runs/46903773165): all four quality gates passed; 12 dependency update proposals resolved. Independent software demonstration, not an official institutional service.

![Della Vita v1.0.1 administrative dashboard — synthetic demonstration](docs/screenshots/v1.0.1/beneficiaries.jpg)

## Why Della Vita?

Social programs need consistent beneficiary records, family relationships, service histories, participation decisions and useful aggregate reports. Della Vita brings these workflows into one application, with permissions and data handling enforced by the API. It goes beyond CRUD: import reconciliation, role and municipality restrictions, consent, event enrollment, concurrent updates, idempotent operations and decision updates without page reloads are part of the design.

## Capabilities

| Area | Implemented functionality |
|---|---|
| Beneficiaries and families | Search, registration, family links, characterization, consent and consolidated history |
| Programs and events | Applications, staff decisions, enrollment, event capacity and independent event identity |
| Follow-up | Service and attention records, administrative validation and participation history |
| Import | CSV, XLS and XLSX, column mapping, duplicate detection and resolution without rewriting source files |
| Reporting | Database-derived aggregate indicators and CSV export; restricted individual reports |
| Accounts | JWT authentication, persistent revocation, roles and territorial restrictions |
| Citizen portal | Personal records, applications, events, service history and long-polling updates |
| Optional AI | Gemini-assisted read-only consultation with server-enforced context restrictions |

The frontend is responsive and uses role-aware navigation. Server-side authorization does not depend on the UI. Human staff retain decision authority.

## Screenshots

Real browser captures from the locally running **v1.0.1** demonstration on 2 December 2026, using fictional beneficiary records. The URABÁ-PAÍS interface is an independent case study, not an official institutional service. Demo counts are not real humanitarian outcomes.

| Sign-in | Beneficiaries and families |
|---|---|
| ![Authentication screen](docs/screenshots/v1.0.1/login.jpg) | ![Beneficiary registry with synthetic records](docs/screenshots/v1.0.1/beneficiaries.jpg) |

| Consolidated 360° record | Programs and participation |
|---|---|
| ![Fictional beneficiary profile](docs/screenshots/v1.0.1/profile.jpg) | ![Program management](docs/screenshots/v1.0.1/programs.jpg) |

| Humanitarian care and follow-up | Events and activities |
|---|---|
| ![Care and follow-up dashboard](docs/screenshots/v1.0.1/follow-up.jpg) | ![Event administration](docs/screenshots/v1.0.1/events.jpg) |

| Aggregate reporting and CSV/Excel import | Optional AI assistant interface |
|---|---|
| ![Aggregate indicators and data import](docs/screenshots/v1.0.1/reports-import.jpg) | ![AI consultation interface; no live provider response demonstrated](docs/screenshots/v1.0.1/assistant.jpg) |

| Users, roles and access | Responsive mobile layout |
|---|---|
| ![Role and account administration](docs/screenshots/v1.0.1/roles.jpg) | <img src="docs/screenshots/v1.0.1/mobile.jpg" alt="Mobile beneficiary dashboard" width="235"> |

Earlier synthetic demonstrations: [citizen portal](docs/screenshots/portal.png) · [mobile citizen portal](docs/screenshots/mobile.png) · [mobile login](docs/screenshots/login-mobile.png) · [original reporting view](docs/screenshots/reports.png) · [original profile](docs/screenshots/profile.png) · [original desktop login](docs/screenshots/login-desktop.png).

No verified public live demo or public video is available.

## Architecture

~~~mermaid
flowchart LR
  U[Staff or citizen] --> UI[React / Vite PWA]
  UI -->|REST / JWT| API[Spring Boot]
  API --> AUTH[Authentication and authorization]
  AUTH --> S[Domain services]
  S --> R[JPA repositories]
  R --> DB[(PostgreSQL)]
  F[Flyway migrations] --> DB
  S --> A[Audit and notifications]
  A --> DB
  S -->|Optional authorized context| G[Gemini]
~~~

Java 25 and Spring Boot provide a typed service layer and transactional business logic. React 19.3.1 supports modular interactive views, and PostgreSQL 17.12 supports relational integrity and transactional updates. Flyway versions schema changes. A monorepo makes the complete system easier to reproduce while allowing independent frontend and API deployments.

| Layer | Technology |
|---|---|
| Frontend | React 19.3.1, Vite 8, Lucide React, PWA |
| Backend | Java 25, Spring Boot 4.2.0, Spring MVC, Spring Security, JPA |
| Database | PostgreSQL 17.12, Flyway V1–V16 |
| Import | Apache POI, Commons CSV |
| Quality | JUnit, Mockito, JaCoCo, SpotBugs, Node test runner, Oxlint, Playwright, axe, GitHub Actions |
| Infrastructure | Docker, Docker Compose, Maven 3.10.0 (Docker build), optional Gemini REST API |

## Quick start

Clone the public repository:

~~~powershell
git clone https://github.com/Janiercraft/Della-Vita.git
cd Della-Vita
~~~

Requirements: Git, Docker with Compose v2, Node.js 24 and npm. Java 25 and Maven are needed only for direct Java development outside Docker. A Gemini key is optional.

From the repository root (PowerShell; on POSIX use cp instead of Copy-Item):

~~~powershell
cd Backend
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
~~~

Edit the local .env before starting: set unique DB_PASSWORD, ADMIN_PASSWORD and a random JWT_SECRET of at least 32 bytes. Keep GEMINI_API_KEY empty for a self-contained demo. Never commit local .env files. Choose ADMIN_USER, keep individual AI context disabled and review CORS_ORIGINS.

~~~powershell
docker compose -p della-vita-demo -f compose.yml -f compose.demo.yml up -d --build --wait
curl.exe http://localhost:8080/actuator/health
~~~

Wait until health reports UP; Flyway initializes PostgreSQL and the initial administrator is created on a new database. Changing the password environment variable does not rotate an existing administrator. Do not reuse a production database or run the demo alongside a conflicting Compose project.

In a second terminal, from the repository root:

~~~powershell
cd Frontend
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
npm ci --ignore-scripts
npm run dev -- --host 127.0.0.1 --port 5173 --strictPort
~~~

Open http://localhost:5173 and log in with your locally configured administrator. PostgreSQL uses 15432, the API uses 8080, the UI uses 5173. VITE_API_URL defaults to http://localhost:8080/api/v1; rebuild when changing it.

Import [the synthetic CSV](Backend/ejemplos/demo_sintetico.csv) in Reports > Indicators > Excel/CSV import. Review mapping and any pending rows before confirmation. Create synthetic operator and citizen accounts to exercise restricted workflows.

To stop without deleting the demonstration database, from Backend:

~~~powershell
docker compose -p della-vita-demo -f compose.yml -f compose.demo.yml stop
~~~

[Backend guide](Backend/README.md) · [Frontend guide](Frontend/README.md) · [Deployment](docs/DEPLOYMENT.md) · [Troubleshooting](docs/TROUBLESHOOTING.md)

For parallel local instances, use distinct DELLA_DB_PORT, DELLA_API_PORT, DELLA_DB_CONTAINER, DELLA_API_CONTAINER, DELLA_DB_VOLUME, DELLA_NETWORK and DELLA_DB_IMAGE values (see Backend/.env.example). Update CORS_ORIGINS and VITE_API_URL to match.

## Repository layout

~~~text
Backend/          Spring Boot API, migrations, tests, Docker and examples
Frontend/         React application, unit and browser checks
.github/          Quality workflow, Dependabot and issue templates
docs/             Architecture, API, quality, screenshots and security guidance
~~~

## Quality and testing

~~~powershell
# Backend: isolated temporary PostgreSQL and Maven verification
cd Backend
docker compose -p della-vita-tests -f compose.pruebas.yml up --build --abort-on-container-exit --exit-code-from pruebas
docker compose -p della-vita-tests -f compose.pruebas.yml down
~~~

~~~powershell
# Frontend: run from the repository root
cd Frontend
npm ci --ignore-scripts
npm test
npm run lint -- --deny-warnings
npm run build
npm audit --audit-level=high
~~~

The quality workflow includes frontend, backend, repository safety and authenticated browser jobs. Optional real-provider tests require an authorized key; default runs do not use Gemini. See [quality scope and limitations](docs/QUALITY.md) and [static-analysis gates](docs/STATIC_ANALYSIS.md). Historical measurements are not production guarantees.

## Security and limitations

JWT revocation, API-side authorization, consent and territory checks, explicit CORS, input validation, optimistic concurrency and idempotency are implemented. Gemini does not execute writes or decide eligibility. Individual AI context is disabled by default. Public deployment, independent security sign-off, human screen-reader acceptance, distributed rate limiting and prolonged mixed-traffic testing require further validation. Use only synthetic records for demonstration. Report vulnerabilities privately; see [SECURITY.md](SECURITY.md).

## Author and use

**[Janiercraft](https://github.com/Janiercraft)** — owner and developer, per the owner's declaration. Independent case study. No open-source license is granted for the application; third-party dependencies retain their own licenses. Visual asset scope is documented in [ASSETS](docs/ASSETS.md).
