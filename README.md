# Della Vita

**Full-stack social and humanitarian program management · independent portfolio project**

[Español](README.es.md) · [Architecture](docs/ARCHITECTURE.md) · [API](docs/API.md) · [Quality](docs/QUALITY.md) · [Security](SECURITY.md)

![Java](https://img.shields.io/badge/Java-25-ED8B00) ![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0.10-6DB33F) ![React](https://img.shields.io/badge/React-19-61DAFB) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17.12-4169E1) ![Docker](https://img.shields.io/badge/Docker-Compose-2496ED) [![Quality gates](https://github.com/Janiercraft/Della-Vita/actions/workflows/quality.yml/badge.svg?branch=main)](https://github.com/Janiercraft/Della-Vita/actions/workflows/quality.yml)

**Status:** portfolio release candidate; stable release and public CI verification pending. Independent maintenance. This is a software demonstration, not an official institutional service.

![Della Vita login, demonstration environment](docs/screenshots/login-desktop.png)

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

Actual captures from an earlier isolated synthetic demonstration of this codebase, not a hosted public service.

| Reporting and import | Consolidated record |
|---|---|
| ![Aggregate reports](docs/screenshots/reports.png) | ![Synthetic consolidated profile](docs/screenshots/profile.png) |

| Citizen portal | Mobile portal |
|---|---|
| ![Program catalog](docs/screenshots/portal.png) | ![Mobile citizen portal](docs/screenshots/mobile.png) |

[Mobile login](docs/screenshots/login-mobile.png) · No public live demo or verified public video link is currently available.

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

Java 25 and Spring Boot provide a typed service layer and transactional business logic. React 19 supports modular interactive views, and PostgreSQL 17.12 supports relational integrity and transactional updates. Flyway versions schema changes. A monorepo makes the complete system easier to reproduce while allowing independent frontend and API deployments.

| Layer | Technology |
|---|---|
| Frontend | React 19, Vite 8, Lucide React, PWA |
| Backend | Java 25, Spring Boot 4.0.10, Spring MVC, Spring Security, JPA |
| Database | PostgreSQL 17.12, Flyway V1–V16 |
| Import | Apache POI, Commons CSV |
| Quality | JUnit, Mockito, JaCoCo, SpotBugs, Node test runner, Oxlint, Playwright, axe, GitHub Actions |
| Infrastructure | Docker, Docker Compose, Maven, optional Gemini REST API |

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
Copy-Item .env.example .env
~~~

Edit the local .env before starting: set unique DB_PASSWORD, ADMIN_PASSWORD and a random JWT_SECRET of at least 32 bytes. Keep GEMINI_API_KEY empty for a self-contained demo. Never commit local .env files. Choose ADMIN_USER, keep individual AI context disabled and review CORS_ORIGINS.

~~~powershell
docker compose -p della-vita-demo -f compose.yml -f compose.demo.yml up -d --build
curl.exe http://localhost:8080/actuator/health
~~~

Wait until health reports UP; Flyway initializes PostgreSQL and the initial administrator is created on a new database. Changing the password environment variable does not rotate an existing administrator. Do not reuse a production database or run the demo alongside a conflicting Compose project.

In a second terminal, from the repository root:

~~~powershell
cd Frontend
Copy-Item .env.example .env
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
