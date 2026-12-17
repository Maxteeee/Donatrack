-- Migración manual para bases MySQL ya existentes.
-- Ejecutar una sola vez sobre notificaciones_db antes de reiniciar el servicio.
-- Es idempotente: si fecha_emision ya existe, no intenta agregarla de nuevo.

SET @tiene_fecha := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'notificacion'
      AND COLUMN_NAME = 'fecha_emision'
);

SET @ddl := IF(
    @tiene_fecha = 0,
    'ALTER TABLE notificacion ADD COLUMN fecha_emision DATETIME(6) NULL AFTER titulo',
    'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE notificacion
SET fecha_emision = COALESCE(fecha_emision, CURRENT_TIMESTAMP(6));

ALTER TABLE notificacion
    MODIFY COLUMN fecha_emision DATETIME(6) NOT NULL;

ALTER TABLE notificacion
    MODIFY COLUMN mensaje TEXT NOT NULL;
