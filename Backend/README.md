# Backend · Della Vita

Java 25 / Spring Boot 4.0.10 / PostgreSQL 17.12. The API implements authentication, role and territory authorization, beneficiary records, import reconciliation, events, reporting, auditing and optional Gemini consultation.

From this directory copy .env.example to .env, set independent local secrets and start:

~~~powershell
docker compose -p della-vita-demo -f compose.yml -f compose.demo.yml up -d --build
curl.exe http://localhost:8080/actuator/health
~~~

Flyway migrations live in src/main/resources/db/migration. Tests live in src/test; Docker test configuration starts isolated temporary PostgreSQL:

~~~powershell
docker compose -p della-vita-tests -f compose.pruebas.yml up --build --abort-on-container-exit --exit-code-from pruebas
docker compose -p della-vita-tests -f compose.pruebas.yml down
~~~

Never run tests against the regular database. See [API](../docs/API.md), [architecture](../docs/ARCHITECTURE.md), [quality](../docs/QUALITY.md) and [root installation](../README.md). Real Gemini tests are optional.
