-- B10: cómo contactar al prestamista y cómo pagarle, para mostrárselo a sus clientes en el portal. Opcionales.
ALTER TABLE configuracion_prestamista ADD COLUMN telefono_contacto VARCHAR(30);
ALTER TABLE configuracion_prestamista ADD COLUMN alias_pago VARCHAR(100);
