-- Misma estructura que database/mysql/02_esquema_pedido.sql y 03_migracion_revision.sql
DROP TABLE IF EXISTS pedido_revision;
DROP TABLE IF EXISTS pedido;

CREATE TABLE pedido (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    cliente         VARCHAR(120)  NOT NULL,
    producto_codigo VARCHAR(30)   NOT NULL,
    producto_nombre VARCHAR(120)  NOT NULL,
    precio_unitario DECIMAL(12,2) NOT NULL,
    cantidad        INT           NOT NULL,
    total           DECIMAL(12,2) NOT NULL,
    fecha           TIMESTAMP(6)  NOT NULL,
    revisado        BOOLEAN       NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id)
);

CREATE TABLE pedido_revision (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    pedido_id      BIGINT       NOT NULL,
    observacion    VARCHAR(250) NOT NULL,
    fecha_revision TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_pedido_revision_pedido UNIQUE (pedido_id),
    CONSTRAINT fk_pedido_revision_pedido FOREIGN KEY (pedido_id) REFERENCES pedido (id)
);
