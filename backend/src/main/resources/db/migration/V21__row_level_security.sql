-- V21: Row Level Security. Segunda cerradura del aislamiento entre prestamistas, independiente de la aplicación:
-- aunque una consulta se olvide del filtro (también el SQL propio), Postgres solo devuelve y acepta filas del
-- prestamista fijado en la conexión (app.prestamista_id). '0' es el contexto de plataforma: ve todo.
-- Sin app.prestamista_id, no hay filas.
--
-- La app se conecta con un usuario que no es dueño de las tablas (lo crea afterMigrate.sql), así que no puede
-- desactivar RLS. FORCE hace que la política aplique también al dueño si no es superusuario: una migración que
-- modifique datos de estas tablas tiene que empezar con SET app.prestamista_id = '0'.

ALTER TABLE clientes  ENABLE ROW LEVEL SECURITY;
ALTER TABLE prestamos ENABLE ROW LEVEL SECURITY;
ALTER TABLE cuotas    ENABLE ROW LEVEL SECURITY;
ALTER TABLE pagos     ENABLE ROW LEVEL SECURITY;
ALTER TABLE usuarios  ENABLE ROW LEVEL SECURITY;

ALTER TABLE clientes  FORCE ROW LEVEL SECURITY;
ALTER TABLE prestamos FORCE ROW LEVEL SECURITY;
ALTER TABLE cuotas    FORCE ROW LEVEL SECURITY;
ALTER TABLE pagos     FORCE ROW LEVEL SECURITY;
ALTER TABLE usuarios  FORCE ROW LEVEL SECURITY;

CREATE POLICY prestamista_aislado ON clientes
    USING (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint)
    WITH CHECK (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint);

CREATE POLICY prestamista_aislado ON prestamos
    USING (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint)
    WITH CHECK (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint);

CREATE POLICY prestamista_aislado ON cuotas
    USING (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint)
    WITH CHECK (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint);

CREATE POLICY prestamista_aislado ON pagos
    USING (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint)
    WITH CHECK (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint);

-- Los usuarios sin prestamista (SUPERADMIN) solo se ven en el contexto de plataforma.
CREATE POLICY prestamista_aislado ON usuarios
    USING (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint)
    WITH CHECK (current_setting('app.prestamista_id', true) = '0'
           OR prestamista_id = NULLIF(current_setting('app.prestamista_id', true), '')::bigint);
