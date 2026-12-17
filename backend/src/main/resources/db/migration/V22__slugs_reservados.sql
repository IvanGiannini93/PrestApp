-- V22: subdominios reservados. El slug de un prestamista es su subdominio; estos son de la plataforma
-- (admin = panel de SUPERADMIN) y ningún prestamista puede tenerlos.
ALTER TABLE prestamistas
    ADD CONSTRAINT ck_prestamistas_slug_reservado CHECK (slug NOT IN ('admin', 'www', 'api', 'app', 'mail'));
