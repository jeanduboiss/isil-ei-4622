-- =====================================================================
-- EI · Deja pedidosdb vacía para repetir los casos C1-C7 desde cero.
-- Solo datos de prueba. Ejecutar con root:
--   mysql -u root pedidosdb < database/mysql/04_reset_datos_prueba.sql
-- Para que el stock coincida, ejecutar también en SQL Server
-- inventario-service/database/02_reset_stock_demo.sql
-- =====================================================================
USE pedidosdb;
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE pedido_revision;
TRUNCATE TABLE pedido;
SET FOREIGN_KEY_CHECKS = 1;
