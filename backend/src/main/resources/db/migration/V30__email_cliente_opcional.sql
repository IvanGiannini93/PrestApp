-- B8: el email del cliente es opcional. Sin email no se le manda el acceso: entra con su documento, por el enlace de
-- invitación que genera el prestamista. La unicidad por prestamista (V20) sigue valiendo para los que lo tienen.
ALTER TABLE clientes ALTER COLUMN email DROP NOT NULL;
