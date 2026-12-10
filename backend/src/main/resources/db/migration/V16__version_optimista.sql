-- V16: versión para bloqueo optimista de préstamos y cuotas (evita actualizaciones perdidas con pagos simultáneos).
ALTER TABLE prestamos ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE cuotas ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
