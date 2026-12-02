-- Repair only primary links withdrawn by the former citizen cancellation flow.
-- Never reactivate administrative withdrawals, inactive records or changed records.
WITH candidatas AS (
    SELECT p.id, a.detalle::jsonb AS detalle
    FROM participacion p
    JOIN LATERAL (
        SELECT operacion, usuario, detalle
        FROM auditoria
        WHERE entidad = 'Participacion' AND id_registro = p.id
        ORDER BY fecha DESC, id DESC LIMIT 1
    ) a ON TRUE
    WHERE p.vinculacion_principal AND p.activo AND p.estado_participacion = 'RETIRADO'
      AND a.operacion = 'RETIRAR'
      AND a.usuario = p.usuario_actualizacion
      AND a.detalle::jsonb->>'motivo' = 'Retiro voluntario desde el portal del beneficiario'
      AND a.detalle::jsonb->'anterior'->>'estadoParticipacion' IN ('INSCRITO','EN_PROCESO')
      AND a.detalle::jsonb->'actual'->>'estadoParticipacion' = 'RETIRADO'
      AND a.detalle::jsonb->'actual'->>'version' = p.version::text
), reparadas AS (
    UPDATE participacion p
    SET estado_participacion = c.detalle->'anterior'->>'estadoParticipacion',
        version = p.version + 1, dt_actualizacion = CURRENT_TIMESTAMP,
        usuario_actualizacion = 'sistema:migracion-v14'
    FROM candidatas c WHERE p.id = c.id
    RETURNING p.id, p.version, p.estado_participacion, p.dt_actualizacion, c.detalle
)
INSERT INTO auditoria(entidad,id_registro,operacion,usuario,fecha,detalle)
SELECT 'Participacion', id, 'REPARAR_VINCULACION_PRINCIPAL', 'sistema:migracion-v14', CURRENT_TIMESTAMP,
       jsonb_build_object(
         'motivo','Restauracion de vinculacion principal retirada por el flujo anterior del portal',
         'anterior',(detalle->'actual') || jsonb_build_object('vinculacionPrincipal',true),
         'actual',(detalle->'actual') || jsonb_build_object('estadoParticipacion',estado_participacion,
                    'version',version,'vinculacionPrincipal',true,'dtActualizacion',dt_actualizacion,
                    'usuarioActualizacion','sistema:migracion-v14')
       )::text
FROM reparadas;
