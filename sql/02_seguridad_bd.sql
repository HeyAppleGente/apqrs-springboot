-- Protege la base de datos con contraseña (corrige el Blocker de SonarQube).
-- Ejecutar UNA vez como administrador (root) en MySQL/MariaDB.

-- 1) Ponerle contraseña al usuario root
ALTER USER 'root'@'localhost' IDENTIFIED BY 'CambiaEstaClaveRoot_2026!';

-- 2) Usuario propio de la aplicación, con permisos mínimos
CREATE USER IF NOT EXISTS 'apqrs_app'@'localhost' IDENTIFIED BY 'CAMBIAR_POR_TU_CLAVE';
GRANT SELECT, INSERT, UPDATE, DELETE ON mydb.* TO 'apqrs_app'@'localhost';
FLUSH PRIVILEGES;

-- 3) Esa MISMA clave va en la variable de entorno DB_PASSWORD (ver README).
