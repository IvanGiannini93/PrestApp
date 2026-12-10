-- V15: versión de credenciales. Cambia con cada cambio de contraseña e invalida los JWT emitidos antes.
ALTER TABLE usuarios ADD COLUMN credenciales_version INTEGER NOT NULL DEFAULT 0;
