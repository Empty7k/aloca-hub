--liquibase formatted sql

--changeset rafaela:001-criacao-trilha-desenvolvimento

CREATE TABLE trilha_desenvolvimento (
    trilha_id INTEGER GENERATED ALWAYS AS IDENTITY,
    nome VARCHAR(20) NOT NULL,
    descricao VARCHAR(50) NOT NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_trilha_desenvolvimento PRIMARY KEY (trilha_id),
    CONSTRAINT uk_trilha_desenvolvimento_nome UNIQUE (nome)
);