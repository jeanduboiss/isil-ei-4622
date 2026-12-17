-- =====================================================================
-- EI · Migración de la revisión (núcleo de la PA4) en pedidos-service
--   mysql -u root pedidosdb < database/mysql/03_migracion_revision.sql
-- Es idempotente: se puede ejecutar más de una vez.
--   pedido.revisado          bandera con valor inicial FALSE
--   pedido_revision          una fila por pedido revisado
--     uk_pedido_revision_pedido  impide la segunda revisión del mismo pedido
--     fk_pedido_revision_pedido  integridad referencial con pedido
-- =====================================================================
USE pedidosdb;

SET @existe := (SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = 'pedidosdb'
                  AND TABLE_NAME = 'pedido'
                  AND COLUMN_NAME = 'revisado');
SET @ddl := IF(@existe = 0,
    'ALTER TABLE pedido ADD COLUMN revisado BOOLEAN NOT NULL DEFAULT FALSE',
    'SELECT ''pedido.revisado ya existe'' AS mensaje');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS pedido_revision (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    pedido_id      BIGINT       NOT NULL,
    observacion    VARCHAR(250) NOT NULL,
    fecha_revision DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_pedido_revision_pedido UNIQUE (pedido_id),
    CONSTRAINT fk_pedido_revision_pedido FOREIGN KEY (pedido_id)
        REFERENCES pedido (id)
);

DESCRIBE pedido;
DESCRIBE pedido_revision;
