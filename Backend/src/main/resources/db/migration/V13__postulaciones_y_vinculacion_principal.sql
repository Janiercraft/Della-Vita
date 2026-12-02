-- Preserve existing enrollment history. The oldest historical participation
-- is the initial institutional link for legacy records without a primary marker.
ALTER TABLE participacion ADD COLUMN vinculacion_principal BOOLEAN NOT NULL DEFAULT FALSE;
WITH primeras AS (
    SELECT DISTINCT ON (id_beneficiario) id
    FROM participacion ORDER BY id_beneficiario, dt_creacion, id
)
UPDATE participacion p SET vinculacion_principal = TRUE
FROM primeras WHERE p.id = primeras.id;
CREATE UNIQUE INDEX ux_participacion_principal ON participacion(id_beneficiario)
    WHERE vinculacion_principal = TRUE;
ALTER TABLE participacion DROP CONSTRAINT ck_estado_participacion;
ALTER TABLE participacion ADD CONSTRAINT ck_estado_participacion
    CHECK (estado_participacion IN ('INSCRITO','EN_PROCESO','FINALIZADO','RETIRADO','POSTULADO','RECHAZADO'));
