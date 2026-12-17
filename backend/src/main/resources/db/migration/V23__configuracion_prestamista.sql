-- V23: configuración propia de cada prestamista (reglas de préstamo, zona horaria, nombre visible y firma de mails).
-- Los valores iniciales salen de la plantilla app.* (ReglasPrestamo, app.zona-horaria, app.mail.firma): los copia la app
-- al crear el prestamista y, al arrancar, para los prestamistas que todavía no tienen fila.

CREATE TABLE configuracion_prestamista (
    prestamista_id     BIGINT PRIMARY KEY REFERENCES prestamistas (id),
    monto_minimo       DECIMAL(12, 2) NOT NULL,
    monto_maximo       DECIMAL(12, 2) NOT NULL,
    tasa_minima        DECIMAL(5, 2)  NOT NULL,
    tasa_maxima        DECIMAL(5, 2)  NOT NULL,
    plazo_minimo       INTEGER        NOT NULL,
    plazo_maximo       INTEGER        NOT NULL,
    dias_gracia_maximo INTEGER        NOT NULL,
    zona_horaria       VARCHAR(64)    NOT NULL,
    nombre_visible     VARCHAR(100)   NOT NULL,
    firma_mails        VARCHAR(100)   NOT NULL,
    updated_at         TIMESTAMP      NOT NULL DEFAULT now(),
    CONSTRAINT ck_configuracion_monto CHECK (monto_minimo > 0 AND monto_minimo <= monto_maximo),
    CONSTRAINT ck_configuracion_tasa CHECK (tasa_minima > 0 AND tasa_minima <= tasa_maxima),
    CONSTRAINT ck_configuracion_plazo CHECK (plazo_minimo >= 1 AND plazo_minimo <= plazo_maximo),
    CONSTRAINT ck_configuracion_dias_gracia CHECK (dias_gracia_maximo >= 0)
);

-- Aislamiento como el resto de las tablas de negocio (V21).
ALTER TABLE configuracion_prestamista ENABLE ROW LEVEL SECURITY;
ALTER TABLE configuracion_prestamista FORCE ROW LEVEL SECURITY;

CREATE POLICY prestamista_aislado ON configuracion_prestamista
    USING (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint)
    WITH CHECK (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint);
