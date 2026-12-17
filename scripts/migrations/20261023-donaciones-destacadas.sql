-- MySQL: ejecutar una sola vez antes de iniciar la versión con destacadas.
ALTER TABLE donacion_segmentada
    ADD COLUMN es_destacada BOOLEAN NOT NULL DEFAULT FALSE;
