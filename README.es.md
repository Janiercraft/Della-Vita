# Della Vita

**Plataforma full-stack de gestión social y humanitaria · proyecto independiente de portafolio**

[English](README.md) · [Arquitectura](docs/ARCHITECTURE.md) · [API](docs/API.md) · [Calidad](docs/QUALITY.md) · [Seguridad](SECURITY.md)

![Java](https://img.shields.io/badge/Java-25-ED8B00) ![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.0.10-6DB33F) ![React](https://img.shields.io/badge/React-19-61DAFB) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17.12-4169E1) ![Docker](https://img.shields.io/badge/Docker-Compose-2496ED) [![Quality gates](https://github.com/Janiercraft/Della-Vita/actions/workflows/quality.yml/badge.svg?branch=main)](https://github.com/Janiercraft/Della-Vita/actions/workflows/quality.yml)

**Estado:** candidato de publicación; versión estable y CI público pendientes de verificación. Mantenimiento independiente. No es un servicio institucional oficial.

![Inicio de sesión en demostración](docs/screenshots/login-desktop.png)

## Problema y propuesta

Los programas sociales necesitan registros coherentes de beneficiarios, relaciones familiares, historiales de atención, decisiones de participación e indicadores útiles. Della Vita centraliza estos flujos con permisos y tratamiento de datos aplicados desde la API. Va más allá de CRUD: conciliación de importaciones, roles y restricciones municipales, consentimiento, inscripciones, concurrencia, operaciones idempotentes y actualización de decisiones sin recargar.

## Funcionalidades

| Área | Capacidad implementada |
|---|---|
| Beneficiarios y familias | Búsqueda, registro, vínculos, caracterización, consentimiento y ficha consolidada |
| Programas y eventos | Postulaciones, decisiones humanas, participaciones, cupos e identidad independiente del evento |
| Atenciones y seguimientos | Registro de ayudas y actividades, validación administrativa e historial |
| Importación | CSV, XLS y XLSX, mapeo, detección de duplicados y resolución sin modificar archivos originales |
| Reportes | Indicadores agregados calculados en base de datos y exportación CSV; fichas individuales restringidas |
| Usuarios y permisos | JWT, revocación persistente, roles y restricciones territoriales |
| Portal del beneficiario | Información propia, solicitudes, eventos, ayudas y actualizaciones mediante long polling |
| IA optativa | Consultas Gemini de solo lectura con restricciones de contexto en el servidor |

La interfaz es responsive y adapta la navegación a los permisos; el backend aplica la autorización independientemente de la interfaz. Las decisiones de asignación siguen en manos del personal autorizado.

## Capturas

Capturas reales de una demostración sintética aislada anterior de este código, no de un servicio público desplegado.

| Indicadores e importación | Ficha consolidada |
|---|---|
| ![Indicadores](docs/screenshots/reports.png) | ![Ficha sintética](docs/screenshots/profile.png) |

| Portal de beneficiario | Vista móvil |
|---|---|
| ![Catálogo de programas](docs/screenshots/portal.png) | ![Portal móvil](docs/screenshots/mobile.png) |

[Inicio de sesión móvil](docs/screenshots/login-mobile.png). No existe por ahora un enlace verificado a una demostración pública o video público.

## Arquitectura y tecnologías

~~~mermaid
flowchart LR
  U[Personal o beneficiario] --> UI[React / Vite PWA]
  UI -->|REST / JWT| API[Spring Boot]
  API --> AUTH[Autenticación y autorización]
  AUTH --> S[Servicios de dominio]
  S --> R[Repositorios JPA]
  R --> DB[(PostgreSQL)]
  F[Migraciones Flyway] --> DB
  S --> A[Auditoría y notificaciones]
  A --> DB
  S -->|Contexto autorizado optativo| G[Gemini]
~~~

Java 25 y Spring Boot permiten servicios tipados y lógica transaccional. React 19 permite vistas modulares; PostgreSQL 17.12 aporta integridad relacional y transacciones. Flyway versiona el esquema. El monorepo facilita la revisión conjunta y permite despliegues independientes.

| Capa | Tecnología |
|---|---|
| Frontend | React 19, Vite 8, Lucide React, PWA |
| Backend | Java 25, Spring Boot 4.0.10, Spring MVC, Spring Security, JPA |
| Base de datos | PostgreSQL 17.12, Flyway V1–V16 |
| Importación | Apache POI, Commons CSV |
| Calidad | JUnit, Mockito, JaCoCo, SpotBugs, Node test runner, Oxlint, Playwright, axe, GitHub Actions |
| Infraestructura | Docker, Docker Compose, Maven y API Gemini optativa |

## Instalación

Clona el repositorio publico:

~~~powershell
git clone https://github.com/Janiercraft/Della-Vita.git
cd Della-Vita
~~~

Requisitos: Git, Docker con Compose v2, Node.js 24 y npm. Java 25 y Maven solo son necesarios para desarrollo Java directo fuera de Docker. No necesitas clave Gemini para las funciones principales.

Desde la raíz (PowerShell; en POSIX utiliza cp en lugar de Copy-Item):

~~~powershell
cd Backend
Copy-Item .env.example .env
~~~

Edita .env: establece DB_PASSWORD, ADMIN_PASSWORD y un JWT_SECRET aleatorio de al menos 32 bytes. Define ADMIN_USER, deja GEMINI_API_KEY vacío, mantén desactivado el contexto individual de IA y revisa CORS_ORIGINS. Nunca subas credenciales ni reutilices una base de producción.

~~~powershell
docker compose -p della-vita-demo -f compose.yml -f compose.demo.yml up -d --build
curl.exe http://localhost:8080/actuator/health
~~~

Espera el estado UP. Flyway inicializa PostgreSQL y la cuenta administrativa se crea en una base nueva. Cambiar ADMIN_PASSWORD no rota una cuenta existente. Evita ejecutar otra instancia con nombres o puertos coincidentes.

En una segunda terminal, desde la raíz:

~~~powershell
cd Frontend
Copy-Item .env.example .env
npm ci --ignore-scripts
npm run dev -- --host 127.0.0.1 --port 5173 --strictPort
~~~

Abre http://localhost:5173 e inicia sesión con el administrador que configuraste. PostgreSQL usa 15432, API 8080 y frontend 5173. VITE_API_URL apunta por defecto a http://localhost:8080/api/v1 y requiere recompilar cuando cambie.

Carga [el CSV sintético](Backend/ejemplos/demo_sintetico.csv) desde Consultas y Ficha 360° > Indicadores y Reportes > Subir archivo Excel/CSV. Revisa el mapeo y las filas pendientes antes de confirmar. Crea cuentas ficticias de operador y beneficiario para probar los permisos.

Para detener sin eliminar los datos de demostración:

~~~powershell
docker compose -p della-vita-demo -f compose.yml -f compose.demo.yml stop
~~~

[Backend](Backend/README.md) · [Frontend](Frontend/README.md) · [Despliegue](docs/DEPLOYMENT.md) · [Solución de problemas](docs/TROUBLESHOOTING.md)

Para instancias locales en paralelo, usa valores distintos para DELLA_DB_PORT, DELLA_API_PORT, DELLA_DB_CONTAINER, DELLA_API_CONTAINER, DELLA_DB_VOLUME, DELLA_NETWORK y DELLA_DB_IMAGE (Backend/.env.example). Ajusta CORS_ORIGINS y VITE_API_URL.

## Estructura

~~~text
Backend/          API, migraciones, pruebas, Docker y ejemplos
Frontend/         Aplicación React, pruebas unitarias y navegador
.github/          Integración continua, Dependabot y plantillas
docs/             Arquitectura, API, calidad, capturas y seguridad
~~~

## Pruebas y calidad

~~~powershell
# Desde la raíz: backend con PostgreSQL temporal aislado
cd Backend
docker compose -p della-vita-tests -f compose.pruebas.yml up --build --abort-on-container-exit --exit-code-from pruebas
docker compose -p della-vita-tests -f compose.pruebas.yml down
~~~

~~~powershell
# Desde la raíz: frontend
cd Frontend
npm ci --ignore-scripts
npm test
npm run lint -- --deny-warnings
npm run build
npm audit --audit-level=high
~~~

El workflow contiene backend, frontend, seguridad y navegador autenticado. Las pruebas reales del proveedor son optativas y requieren una clave autorizada. Los resultados históricos no son garantías de producción. Consulta [calidad y limitaciones](docs/QUALITY.md) y [análisis estático](docs/STATIC_ANALYSIS.md).

## Seguridad y limitaciones

JWT con revocación, autorización en API, consentimiento, permisos territoriales, CORS explícito, validación, concurrencia optimista e idempotencia. Gemini no modifica registros ni asigna ayudas. El contexto individual de IA está desactivado por defecto. Quedan por validar el despliegue público, auditoría independiente firmada, aceptación humana con lectores de pantalla, límites distribuidos y carga mixta prolongada. Usa exclusivamente registros sintéticos para demostraciones. Reporta vulnerabilidades de forma privada según [SECURITY.md](SECURITY.md).

## Autoría y uso

**[Janiercraft](https://github.com/Janiercraft)** — propietario y desarrollador conforme a su declaración expresa. Caso de estudio independiente. No se concede licencia abierta del código; las dependencias conservan sus licencias. Consulta el alcance de recursos visuales en [ASSETS](docs/ASSETS.md).
