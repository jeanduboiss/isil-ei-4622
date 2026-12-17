-- =====================================================================
-- EI · Tabla base pedido (estado de partida de los ZIP del docente)
--   mysql -u root pedidosdb < database/mysql/02_esquema_pedido.sql
-- Se puede ejecutar más de una vez.
-- =====================================================================
USE pedidosdb;

CREATE TABLE IF NOT EXISTS pedido (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    cliente         VARCHAR(120)  NOT NULL,
    producto_codigo VARCHAR(30)   NOT NULL,
    producto_nombre VARCHAR(120)  NOT NULL,
    precio_unitario DECIMAL(12,2) NOT NULL,
    cantidad        INT           NOT NULL,
    total           DECIMAL(12,2) NOT NULL,
    fecha           DATETIME(6)   NOT NULL,
    PRIMARY KEY (id)
);
