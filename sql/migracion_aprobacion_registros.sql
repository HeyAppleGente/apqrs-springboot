-- Ejecutar una sola vez ANTES de desplegar la versión que incorpora aprobación de cuentas.
-- Los usuarios que ya existen quedan activos para no interrumpir sus accesos.
-- Antes de ejecutarla, respalda la base de datos y comprueba duplicados con:
-- SELECT correo, COUNT(*) FROM Usuario GROUP BY correo HAVING COUNT(*) > 1;
-- SELECT documento, COUNT(*) FROM Usuario GROUP BY documento HAVING COUNT(*) > 1;
-- Corrige manualmente los duplicados antes de continuar. Ejecutar una sola vez.

ALTER TABLE Usuario
  ADD COLUMN estado_cuenta VARCHAR(20) NOT NULL DEFAULT 'ACTIVO';

ALTER TABLE Usuario
  ADD CONSTRAINT uq_usuario_correo UNIQUE (correo),
  ADD CONSTRAINT uq_usuario_documento UNIQUE (documento);
