# Architecture

Della Vita is a modular monolith with a separately built SPA. React organizes views by business module and shared layout, auth and API utilities. The API accepts REST requests, validates DTOs and enforces authentication and authorization in Spring Security and service layers. Services use JPA repositories against PostgreSQL; Flyway migrations V1–V16 are the canonical schema history. Domain rules stay server-side. Gemini is optional and consultative.

~~~mermaid
flowchart LR
  U[Browser] --> UI[React / Vite]
  UI --> API[Spring MVC controllers]
  API --> SEC[Spring Security / JWT]
  SEC --> S[Domain services]
  S --> J[JPA repositories]
  J --> DB[(PostgreSQL)]
  S --> AUD[Audit and notification logic]
  AUD --> DB
  F[Flyway] --> DB
  S --> G[Optional Gemini API]
~~~

## Data model

Selected relationships declared by database migrations; this is not the full physical schema.

~~~mermaid
erDiagram
    BENEFICIARIO ||--o{ PARTICIPACION : participates
    PROGRAMA ||--o{ PARTICIPACION : contains
    PARTICIPACION ||--o{ ATENCION : receives
    PARTICIPACION ||--o{ SEGUIMIENTO : tracks
    FAMILIA ||--o{ INTEGRANTE_FAMILIA : contains
    BENEFICIARIO ||--o{ INTEGRANTE_FAMILIA : links
    PROGRAMA ||--o{ EVENTO : schedules
    EVENTO ||--o{ INSCRIPCION_EVENTO : enrolls
    BENEFICIARIO ||--o{ INSCRIPCION_EVENTO : registers
    IMPORTACION ||--o{ FILA_IMPORTACION : processes
~~~

Other tables include usuario, catalogo, auditoria, control_importacion and jwt_revocado. See Backend/src/main/resources/db/migration. Preserve applied migration checksums and introduce new migrations for schema changes.

## Decisions

- Relational storage matches the relationships and transactional invariants.
- A modular monolith avoids unnecessary distributed coordination for this demonstration.
- A monorepo with independent React and API folders supports integrated QA and separate deployment.
- JWT sessions are checked against account and revocation state; authorization is enforced by the server.
- Import reconciliation is separated from the source file; concurrent edits use record versioning.
- Gemini is not a source of authorization or a transaction executor.

Not a validated production or multi-tenant service. Production requires an independent threat model, privacy assessment, TLS, external secret storage, backup policy and operational validation.
