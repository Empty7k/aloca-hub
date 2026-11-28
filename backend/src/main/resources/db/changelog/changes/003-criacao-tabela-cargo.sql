--liquibase formatted sql

--changeset lucas:003-criacao-tabela-cargo

CREATE TABLE cargo (
    cargo_id INTEGER GENERATED ALWAYS AS IDENTITY,
    nome VARCHAR(50) NOT NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_cargo PRIMARY KEY (cargo_id),
    CONSTRAINT uk_cargo_nome UNIQUE (nome)
);