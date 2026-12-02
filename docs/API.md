# REST API overview

Base path: /api/v1. Login issues a JWT; authenticated requests use Authorization: Bearer followed by the issued token. State-changing requests use X-Requested-With: gestion-beneficiarios. Responses are JSON; pagination uses pagina and tamanio where supported. Check controller contracts and supplied Postman examples for request bodies and status codes.

| Method | Path | Purpose |
|---|---|---|
| POST | /auth/login | Authenticate |
| GET | /auth/me | Verify session |
| POST | /auth/logout | Revoke session |
| GET | /beneficiarios/{id}/historial | Consolidated profile |
| GET | /reportes/resumen | Aggregate reporting |
| POST | /importaciones/analizar | Analyze import columns |
| POST | /importaciones/auto | Automatic import mapping |
| POST | /importaciones/{id}/confirmar | Process batch |
| GET | /importaciones/{id}/filas | Per-row outcomes |
| GET | /importaciones/{id}/reporte | CSV report |
| POST | /importaciones/{id}/filas/{idFila}/resolver | Resolve a match |
| POST | /eventos/postularme/{idPrograma} | Apply to a program |
| POST | /eventos/programas/participaciones/{idParticipacion}/decision | Staff decision |
| GET | /eventos/mis-participaciones/cambios | Long polling |
| POST | /ia/chat | Optional consultation |
| POST | /ia/resumen | Administrative summary |
| GET | /ia/sugerencias | Role-specific suggestions |

API health: http://localhost:8080/actuator/health. Optional local Swagger: http://localhost:8080/swagger-ui/index.html when enabled; do not expose it in production. Use the [Postman collection](../Backend/ejemplos/gestion-beneficiarios.postman_collection.json) and [AI collection](../Backend/postman/URABA_PAIS_IA_Gemini.postman_collection.json) with local credentials and synthetic records.

Server-side role and territory constraints apply to direct API calls. Incompatible concurrent updates may return HTTP 409; re-read the record before retrying.
