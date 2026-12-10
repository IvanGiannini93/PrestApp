-- V13: el código de recuperación se guarda hasheado y cuenta los intentos fallidos.
ALTER TABLE usuarios ADD COLUMN reset_token_intentos INTEGER NOT NULL DEFAULT 0;

-- Los códigos vigentes se guardaban en texto plano: se invalidan.
UPDATE usuarios SET reset_token = NULL, reset_token_expiry = NULL WHERE reset_token IS NOT NULL;
