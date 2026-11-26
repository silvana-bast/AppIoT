-- Segunda entrega: identificador uuid para la sincronizacion del modo sin conexion.
-- Ejecutar una vez en MariaDB (base appiot). Se puede repetir sin error (IF NOT EXISTS).
USE appiot;

ALTER TABLE usuarios
    ADD COLUMN IF NOT EXISTS uuid VARCHAR(36) NULL AFTER id,
    ADD UNIQUE INDEX IF NOT EXISTS uq_usuarios_uuid (uuid);

-- Opcional pero recomendado: asigna un uuid a los usuarios que ya existian.
UPDATE usuarios SET uuid = UUID() WHERE uuid IS NULL;

-- Verificacion
SELECT id, uuid, nombres, apellidos, email FROM usuarios ORDER BY id;
