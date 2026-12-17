-- Callback de Flyway: corre después de cada migrate (en cada arranque), con el usuario dueño del esquema.
-- Asegura el usuario de base de la aplicación y le da permisos sobre las tablas actuales: puede leer y escribir
-- datos, pero no es dueño de nada, así que no puede cambiar el esquema ni saltear Row Level Security (V21).
-- Crearlo necesita un dueño con CREATEROLE (el usuario de la imagen oficial de Postgres lo tiene). Si no, crearlo
-- a mano una vez: CREATE ROLE <DB_APP_USERNAME> LOGIN PASSWORD '<DB_APP_PASSWORD>';

DO $$
DECLARE
    puede_crear boolean := (SELECT rolsuper OR rolcreaterole FROM pg_roles WHERE rolname = current_user);
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = '${appUser}') THEN
        IF NOT puede_crear THEN
            RAISE EXCEPTION 'Falta el usuario de base de la app "%" y "%" no puede crearlo (sin CREATEROLE). '
                'Crearlo a mano: CREATE ROLE "%" LOGIN PASSWORD ''...'';', '${appUser}', current_user, '${appUser}';
        END IF;
        EXECUTE format('CREATE ROLE %I LOGIN PASSWORD %L NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE',
                       '${appUser}', '${appPassword}');
    ELSIF puede_crear THEN
        EXECUTE format('ALTER ROLE %I WITH LOGIN PASSWORD %L NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE',
                       '${appUser}', '${appPassword}');
    END IF;
END $$;

GRANT USAGE ON SCHEMA public TO "${appUser}";
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO "${appUser}";
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO "${appUser}";
REVOKE ALL ON flyway_schema_history FROM "${appUser}";
GRANT SELECT ON flyway_schema_history TO "${appUser}";
