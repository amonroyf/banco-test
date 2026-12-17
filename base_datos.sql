-- =====================================================================
-- base_datos.sql  ·  Script de entidades y esquema
-- =====================================================================
CREATE DATABASE clientes_db;
CREATE DATABASE cuentas_db;

-- ---------------------------------------------------------------------
-- Esquema cliente-persona
-- ---------------------------------------------------------------------
\c clientes_db

CREATE TABLE persona (
    identificacion BIGINT       PRIMARY KEY,
    dtype          VARCHAR(31)  NOT NULL DEFAULT 'Cliente',
    nombre         VARCHAR(100) NOT NULL,
    genero         VARCHAR(20),
    edad           INT,
    direccion      VARCHAR(200),
    telefono       VARCHAR(20)
);

CREATE TABLE cliente (
    identificacion BIGINT       PRIMARY KEY REFERENCES persona(identificacion),
    cliente_id     BIGINT       NOT NULL UNIQUE,
    contrasena     VARCHAR(100) NOT NULL,
    estado         BOOLEAN      NOT NULL DEFAULT TRUE
);

INSERT INTO persona(identificacion, nombre, genero, edad, direccion, telefono) VALUES
 (1700000001,'José Lema',       'M',30,'Otavalo Ciceni principal','098254185'),
 (1700000002,'Marianela Montalvo','F',28,'Amazonas',               '097548965'),
 (1700000003,'Juan Osorio',     'M',35,'3 segundo y equinoxial',   '098874587');

INSERT INTO cliente(identificacion, cliente_id, contrasena, estado) VALUES
 (1700000001, 1, '1234', TRUE),
 (1700000002, 2, '5678', TRUE),
 (1700000003, 3, '1245', TRUE);

-- ---------------------------------------------------------------------
-- Esquema cuenta-movimiento
-- ---------------------------------------------------------------------
\c cuentas_db

CREATE TABLE cliente_snapshot (
    cliente_id     BIGINT PRIMARY KEY,
    identificacion BIGINT,
    nombre         VARCHAR(100),
    estado         BOOLEAN,
    updated_at     TIMESTAMP
);

CREATE TABLE cuenta (
    numero_cuenta BIGINT        PRIMARY KEY,
    tipo_cuenta   VARCHAR(20)   NOT NULL CHECK (tipo_cuenta IN ('AHORRO','CORRIENTE')),
    saldo_inicial NUMERIC(19,2) NOT NULL,
    saldo_actual  NUMERIC(19,2) NOT NULL,
    estado        BOOLEAN       NOT NULL DEFAULT TRUE,
    cliente_id    BIGINT        NOT NULL,
    version       BIGINT        NOT NULL DEFAULT 0
);

CREATE TABLE movimiento (
    id              BIGSERIAL    PRIMARY KEY,
    numero_cuenta   BIGINT       NOT NULL REFERENCES cuenta(numero_cuenta),
    fecha           TIMESTAMP    NOT NULL,
    tipo_movimiento VARCHAR(20)  NOT NULL CHECK (tipo_movimiento IN ('DEPOSITO','RETIRO')),
    valor           NUMERIC(19,2) NOT NULL,
    saldo           NUMERIC(19,2) NOT NULL,
    idempotency_key VARCHAR(100) UNIQUE
);

INSERT INTO cliente_snapshot(cliente_id, identificacion, nombre, estado, updated_at) VALUES
 (1,1700000001,'José Lema',        TRUE, NOW()),
 (2,1700000002,'Marianela Montalvo',TRUE, NOW()),
 (3,1700000003,'Juan Osorio',      TRUE, NOW());

INSERT INTO cuenta(numero_cuenta, tipo_cuenta, saldo_inicial, saldo_actual, estado, cliente_id) VALUES
 (478758,'AHORRO',    2000,2000,TRUE,1),
 (225487,'CORRIENTE',  100, 100,TRUE,2),
 (495878,'AHORRO',       0,   0,TRUE,3),
 (496825,'AHORRO',     540, 540,TRUE,2),
 (585545,'CORRIENTE', 1000,1000,TRUE,1);
