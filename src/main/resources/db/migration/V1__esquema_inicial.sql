-- Esquema inicial de Postres Mor.
-- Todas las tablas usan UUID generado en el celular y columnas de sincronización:
--   actualizado_en: hora de la edición en el celular (gana la más reciente)
--   servidor_en:    hora en que el servidor guardó el registro (cursor de descarga)
--   eliminado:      borrado lógico, para que los borrados también se sincronicen

CREATE TABLE producto (
    id              UUID PRIMARY KEY,
    nombre          VARCHAR(120)   NOT NULL,
    precio          NUMERIC(12, 2) NOT NULL,
    activo          BOOLEAN        NOT NULL DEFAULT TRUE,
    actualizado_en  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    servidor_en     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    eliminado       BOOLEAN        NOT NULL DEFAULT FALSE
);

CREATE TABLE cliente (
    id              UUID PRIMARY KEY,
    nombre          VARCHAR(120) NOT NULL,
    telefono        VARCHAR(40),
    notas           VARCHAR(500),
    actualizado_en  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    servidor_en     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    eliminado       BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE pedido (
    id              UUID PRIMARY KEY,
    cliente_id      UUID         NOT NULL REFERENCES cliente (id),
    fecha_pedido    DATE         NOT NULL,
    fecha_entrega   DATE,
    estado          VARCHAR(20)  NOT NULL,
    notas           VARCHAR(500),
    actualizado_en  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    servidor_en     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    eliminado       BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE pedido_item (
    id              UUID PRIMARY KEY,
    pedido_id       UUID           NOT NULL REFERENCES pedido (id) ON DELETE CASCADE,
    producto_id     UUID           NOT NULL REFERENCES producto (id),
    cantidad        INTEGER        NOT NULL,
    precio_unitario NUMERIC(12, 2) NOT NULL
);

CREATE TABLE pago (
    id              UUID PRIMARY KEY,
    pedido_id       UUID           NOT NULL REFERENCES pedido (id),
    monto           NUMERIC(12, 2) NOT NULL,
    metodo          VARCHAR(20)    NOT NULL,
    fecha           DATE           NOT NULL,
    notas           VARCHAR(500),
    actualizado_en  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    servidor_en     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    eliminado       BOOLEAN        NOT NULL DEFAULT FALSE
);

CREATE TABLE produccion (
    id              UUID PRIMARY KEY,
    producto_id     UUID         NOT NULL REFERENCES producto (id),
    cantidad        INTEGER      NOT NULL,
    tipo            VARCHAR(20)  NOT NULL,
    fecha           DATE         NOT NULL,
    notas           VARCHAR(500),
    actualizado_en  TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    servidor_en     TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    eliminado       BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_producto_servidor_en   ON producto (servidor_en);
CREATE INDEX idx_cliente_servidor_en    ON cliente (servidor_en);
CREATE INDEX idx_pedido_servidor_en     ON pedido (servidor_en);
CREATE INDEX idx_pago_servidor_en       ON pago (servidor_en);
CREATE INDEX idx_produccion_servidor_en ON produccion (servidor_en);
CREATE INDEX idx_pedido_item_pedido     ON pedido_item (pedido_id);
