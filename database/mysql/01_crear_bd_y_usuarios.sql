-- =====================================================================
-- EI · Base de datos pedidosdb y usuarios de laboratorio (MySQL 8+)
--   mysql -u root < database/mysql/01_crear_bd_y_usuarios.sql
-- Las contraseñas son las de laboratorio que traen los application.properties
-- de los ZIP; en otro entorno se reemplazan con DB_USERNAME / DB_PASSWORD.
-- =====================================================================
CREATE DATABASE IF NOT EXISTS pedidosdb
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- pedidos-service: lectura y escritura sobre pedidosdb
CREATE USER IF NOT EXISTS 'spedidos_app'@'localhost' IDENTIFIED BY 'userapp_2026!';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON pedidosdb.* TO 'spedidos_app'@'localhost';

-- pedidos-reportes-service: solo lectura (consultas históricas por JDBC)
CREATE USER IF NOT EXISTS 'spedidos_reportes'@'localhost' IDENTIFIED BY 'ReportesDemo2026!';
GRANT SELECT ON pedidosdb.* TO 'spedidos_reportes'@'localhost';

FLUSH PRIVILEGES;
