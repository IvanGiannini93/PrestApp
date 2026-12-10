-- V18: restricciones faltantes y sobrantes.

-- Un préstamo no puede tener dos cuotas con el mismo número.
ALTER TABLE cuotas ADD CONSTRAINT uq_cuotas_prestamo_numero UNIQUE (prestamo_id, numero_cuota);

-- Legacy de V2: impedía registrar dos clientes con el mismo nombre y razón social (homónimos).
-- La identidad del cliente la dan documento y email (V8).
ALTER TABLE clientes DROP CONSTRAINT IF EXISTS uq_clientes_razon_responsable;

-- El username del cliente es su email (hasta 100 caracteres, como clientes.email).
ALTER TABLE usuarios ALTER COLUMN username TYPE VARCHAR(100);

-- Índice redundante: la restricción UNIQUE de username ya crea uno.
DROP INDEX IF EXISTS idx_usuarios_username;
