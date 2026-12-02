CREATE TABLE jwt_revocado (
    jti VARCHAR(36) PRIMARY KEY,
    vence_en TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_jwt_revocado_vence ON jwt_revocado(vence_en);