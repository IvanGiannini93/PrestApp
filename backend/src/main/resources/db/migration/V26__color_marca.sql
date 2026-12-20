-- V26: color de marca de cada prestamista (uno de los cinco de la paleta: todos AA con texto blanco y ajenos a los
-- colores de estado). Lo devuelve el dato público del login (B1) y lo elige el prestamista en su configuración (B2).
-- Solo agrega una columna con valor por defecto: no modifica datos, así que no necesita SET app.prestamista_id.

ALTER TABLE configuracion_prestamista
    ADD COLUMN color_marca VARCHAR(20) NOT NULL DEFAULT 'VERDE';

ALTER TABLE configuracion_prestamista
    ADD CONSTRAINT ck_configuracion_color_marca
        CHECK (color_marca IN ('VERDE', 'PETROLEO', 'AZUL', 'VIOLETA', 'GRAFITO'));
