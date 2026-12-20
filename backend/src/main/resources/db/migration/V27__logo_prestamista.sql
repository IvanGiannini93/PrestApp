-- V27: logo de cada prestamista. Va en una tabla aparte (y no en configuracion_prestamista) para que la configuración,
-- que se cachea y se lee en cada pedido, no cargue los bytes de la imagen. Solo PNG, JPEG o WebP (nunca SVG, que puede
-- traer scripts), hasta 200 KB: lo valida la app por el contenido del archivo; el CHECK de tamaño es la red de abajo.

CREATE TABLE logo_prestamista (
    prestamista_id BIGINT PRIMARY KEY REFERENCES prestamistas (id),
    contenido      BYTEA       NOT NULL,
    tipo           VARCHAR(20) NOT NULL,
    updated_at     TIMESTAMP   NOT NULL DEFAULT now(),
    CONSTRAINT ck_logo_tipo CHECK (tipo IN ('image/png', 'image/jpeg', 'image/webp')),
    CONSTRAINT ck_logo_tamano CHECK (octet_length(contenido) BETWEEN 1 AND 204800)
);

-- Aislamiento como el resto de las tablas de negocio (V21, V23).
ALTER TABLE logo_prestamista ENABLE ROW LEVEL SECURITY;
ALTER TABLE logo_prestamista FORCE ROW LEVEL SECURITY;

CREATE POLICY prestamista_aislado ON logo_prestamista
    USING (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint)
    WITH CHECK (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint);
