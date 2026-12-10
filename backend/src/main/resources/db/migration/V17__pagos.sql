-- V17: registro de pagos con auditoría y anulación (sin pagos parciales: el monto es el de la cuota).
CREATE TABLE pagos (
    id               BIGSERIAL PRIMARY KEY,
    cuota_id         BIGINT         NOT NULL REFERENCES cuotas (id),
    monto            NUMERIC(12, 2) NOT NULL CHECK (monto > 0),
    fecha_pago       DATE           NOT NULL,
    medio_pago       VARCHAR(20)    NOT NULL,
    registrado_por   VARCHAR(100)   NOT NULL,
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    anulado          BOOLEAN        NOT NULL DEFAULT FALSE,
    motivo_anulacion VARCHAR(255),
    anulado_por      VARCHAR(100),
    anulado_at       TIMESTAMP,
    CONSTRAINT ck_pagos_anulacion CHECK (
        anulado = FALSE OR (motivo_anulacion IS NOT NULL AND anulado_por IS NOT NULL AND anulado_at IS NOT NULL))
);

-- Una cuota tiene a lo sumo un pago vigente.
CREATE UNIQUE INDEX uq_pagos_cuota_vigente ON pagos (cuota_id) WHERE anulado = FALSE;
CREATE INDEX idx_pagos_cuota ON pagos (cuota_id);

-- Las cuotas pagadas antes de esta migración quedan con un pago sin medio conocido, para que se puedan anular.
INSERT INTO pagos (cuota_id, monto, fecha_pago, medio_pago, registrado_por)
SELECT id, monto, COALESCE(fecha_pago, CURRENT_DATE), 'NO_REGISTRADO', 'migracion'
FROM cuotas
WHERE estado = 'PAGADA';
