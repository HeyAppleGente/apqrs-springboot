-- =====================================================================
-- Migración: el RESIDENTE agenda sus citas (según la disponibilidad del administrador)
-- =====================================================================
-- Ejecutar UNA vez, después de 01_BD.sql.
--
-- 1) Verifica que no haya dos citas ACTIVAS en la misma fecha y hora (esta consulta debe devolver 0 filas):
SELECT fecha, hora, COUNT(*) AS repetidas
FROM Citas
WHERE cancelada = 0
GROUP BY fecha, hora
HAVING COUNT(*) > 1;
-- Si devuelve filas, cancela o mueve las duplicadas ANTES de continuar.

-- 2) Garantía a nivel de base de datos: un mismo cupo solo puede tener UNA cita activa.
--    La columna es "virtual" (se calcula sola) y vale NULL cuando la cita está cancelada,
--    así que un cupo cancelado queda libre y puede volver a tomarse.
--    Así, aunque dos residentes pulsen "Confirmar" en el mismo segundo, MySQL rechaza al segundo
--    y la aplicación le muestra "Ese horario acaba de ser tomado por otra persona".
ALTER TABLE Citas
  ADD COLUMN cupo_activo VARCHAR(30)
      GENERATED ALWAYS AS (IF(cancelada = 0, CONCAT(fecha, ' ', hora), NULL)) VIRTUAL,
  ADD UNIQUE KEY uq_citas_cupo_activo (cupo_activo);

-- 3) Las columnas reprogramacion_solicitada y mensaje_reprogramacion ya no se usan
--    (el residente reprograma directamente). Pueden quedarse sin problema; si quieres limpiarlas:
-- ALTER TABLE Citas DROP COLUMN reprogramacion_solicitada, DROP COLUMN mensaje_reprogramacion;
