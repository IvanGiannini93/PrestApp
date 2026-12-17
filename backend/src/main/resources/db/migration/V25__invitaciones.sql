-- V25: invitaciones de clientes por enlace (y QR): https://<slug>.<dominio>/invitacion/<token>.
-- Se guarda solo el hash del token (SHA-256, hex). Un solo uso (usada_en) y vencimiento (expira_en).

CREATE TABLE invitaciones (
    id             BIGSERIAL    PRIMARY KEY,
    prestamista_id BIGINT       NOT NULL REFERENCES prestamistas(id),
    cliente_id     BIGINT       NOT NULL REFERENCES clientes(id),
    token_hash     VARCHAR(64)  NOT NULL,
    expira_en      TIMESTAMP    NOT NULL,
    usada_en       TIMESTAMP,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_invitaciones_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_invitaciones_cliente ON invitaciones (cliente_id);

-- Aislamiento como el resto de las tablas de negocio (V21).
ALTER TABLE invitaciones ENABLE ROW LEVEL SECURITY;
ALTER TABLE invitaciones FORCE ROW LEVEL SECURITY;

CREATE POLICY prestamista_aislado ON invitaciones
    USING (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint)
    WITH CHECK (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint);
