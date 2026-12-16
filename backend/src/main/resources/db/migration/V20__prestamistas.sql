-- V20: multi-tenant. Cada fila de negocio y cada usuario pertenece a un prestamista.

CREATE TABLE prestamistas (
    id         BIGSERIAL PRIMARY KEY,
    nombre     VARCHAR(150) NOT NULL,
    slug       VARCHAR(50)  NOT NULL,
    estado     VARCHAR(20)  NOT NULL DEFAULT 'ACTIVO',
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_prestamistas_slug UNIQUE (slug),
    CONSTRAINT chk_prestamistas_estado CHECK (estado IN ('ACTIVO', 'SUSPENDIDO')),
    CONSTRAINT chk_prestamistas_slug CHECK (slug ~ '^[a-z0-9]([a-z0-9-]*[a-z0-9])?$')
);

-- Prestamista inicial: recibe los datos que ya existen. Siempre hay al menos uno, el admin de V5.
-- En una base nueva queda vacío salvo por ese admin; el alta de prestamistas reales llega con el rol SUPERADMIN.
INSERT INTO prestamistas (nombre, slug) VALUES ('Prestamista inicial', 'inicial');

ALTER TABLE clientes  ADD COLUMN prestamista_id BIGINT;
ALTER TABLE prestamos ADD COLUMN prestamista_id BIGINT;
ALTER TABLE cuotas    ADD COLUMN prestamista_id BIGINT;
ALTER TABLE pagos     ADD COLUMN prestamista_id BIGINT;
ALTER TABLE usuarios  ADD COLUMN prestamista_id BIGINT;

UPDATE clientes  SET prestamista_id = (SELECT id FROM prestamistas WHERE slug = 'inicial');
UPDATE prestamos SET prestamista_id = (SELECT id FROM prestamistas WHERE slug = 'inicial');
UPDATE cuotas    SET prestamista_id = (SELECT id FROM prestamistas WHERE slug = 'inicial');
UPDATE pagos     SET prestamista_id = (SELECT id FROM prestamistas WHERE slug = 'inicial');
UPDATE usuarios  SET prestamista_id = (SELECT id FROM prestamistas WHERE slug = 'inicial');

ALTER TABLE clientes  ALTER COLUMN prestamista_id SET NOT NULL;
ALTER TABLE prestamos ALTER COLUMN prestamista_id SET NOT NULL;
ALTER TABLE cuotas    ALTER COLUMN prestamista_id SET NOT NULL;
ALTER TABLE pagos     ALTER COLUMN prestamista_id SET NOT NULL;

ALTER TABLE clientes  ADD CONSTRAINT fk_clientes_prestamista  FOREIGN KEY (prestamista_id) REFERENCES prestamistas(id);
ALTER TABLE prestamos ADD CONSTRAINT fk_prestamos_prestamista FOREIGN KEY (prestamista_id) REFERENCES prestamistas(id);
ALTER TABLE cuotas    ADD CONSTRAINT fk_cuotas_prestamista    FOREIGN KEY (prestamista_id) REFERENCES prestamistas(id);
ALTER TABLE pagos     ADD CONSTRAINT fk_pagos_prestamista     FOREIGN KEY (prestamista_id) REFERENCES prestamistas(id);
ALTER TABLE usuarios  ADD CONSTRAINT fk_usuarios_prestamista  FOREIGN KEY (prestamista_id) REFERENCES prestamistas(id);

-- Solo un usuario de la plataforma (SUPERADMIN, que llega en un ticket posterior) puede no tener prestamista.
ALTER TABLE usuarios ADD CONSTRAINT chk_usuarios_prestamista CHECK (prestamista_id IS NOT NULL OR rol = 'SUPERADMIN');

CREATE INDEX idx_prestamos_prestamista ON prestamos (prestamista_id);
CREATE INDEX idx_cuotas_prestamista    ON cuotas (prestamista_id);
CREATE INDEX idx_pagos_prestamista     ON pagos (prestamista_id);

-- Unicidad por prestamista: la misma persona puede ser cliente de dos prestamistas.
-- Los índices únicos empiezan por prestamista_id, así que también sirven para filtrar clientes y usuarios.
ALTER TABLE clientes DROP CONSTRAINT IF EXISTS uk_clientes_documento;
ALTER TABLE clientes DROP CONSTRAINT IF EXISTS uk_clientes_email;
ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS usuarios_username_key;

ALTER TABLE clientes ADD CONSTRAINT uk_clientes_prestamista_documento UNIQUE (prestamista_id, documento);
ALTER TABLE clientes ADD CONSTRAINT uk_clientes_prestamista_email     UNIQUE (prestamista_id, email);
ALTER TABLE usuarios ADD CONSTRAINT uk_usuarios_prestamista_username  UNIQUE (prestamista_id, username);

-- Si en alguna base las restricciones globales tuvieran otro nombre, el DROP ... IF EXISTS no las saca:
-- mejor fallar acá que dejar la unicidad global activa sin avisar.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_constraint
               WHERE contype = 'u'
                 AND ((conrelid = 'usuarios'::regclass AND pg_get_constraintdef(oid) = 'UNIQUE (username)')
                   OR (conrelid = 'clientes'::regclass AND pg_get_constraintdef(oid) IN ('UNIQUE (documento)', 'UNIQUE (email)')))) THEN
        RAISE EXCEPTION 'V20: quedó una restricción UNIQUE global en usuarios.username o clientes.documento/email; borrala a mano y volvé a migrar';
    END IF;
END $$;
