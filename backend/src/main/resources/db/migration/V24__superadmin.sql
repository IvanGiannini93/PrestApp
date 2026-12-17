-- V24: rol SUPERADMIN (dueño de la plataforma, sin prestamista) y último acceso de cada usuario.

ALTER TABLE usuarios DROP CONSTRAINT chk_usuarios_rol;
ALTER TABLE usuarios ADD CONSTRAINT chk_usuarios_rol CHECK (rol IN ('SUPERADMIN', 'ADMIN', 'CLIENTE'));

-- UNIQUE (prestamista_id, username) no compara filas con prestamista_id NULL: el username del superadmin
-- necesita su propio índice único.
CREATE UNIQUE INDEX uk_usuarios_superadmin_username ON usuarios (username) WHERE prestamista_id IS NULL;

-- Para las métricas de la plataforma (último acceso de cada prestamista).
ALTER TABLE usuarios ADD COLUMN ultimo_acceso TIMESTAMP;
