-- V14: marca a los usuarios que tienen que cambiar la contraseña antes de usar la app.
ALTER TABLE usuarios ADD COLUMN debe_cambiar_password BOOLEAN NOT NULL DEFAULT FALSE;

-- La contraseña inicial de los clientes existentes era su teléfono: se les pide cambiarla en el próximo login.
UPDATE usuarios SET debe_cambiar_password = TRUE WHERE rol = 'CLIENTE';
