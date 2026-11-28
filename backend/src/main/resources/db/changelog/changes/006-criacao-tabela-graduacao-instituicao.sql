--liquibase formatted sql

--changeset david:006-criacao-tabela-graduacao-instituicao

CREATE TABLE graduacao_instituicao (
    graduacao_instituicao_id INTEGER GENERATED ALWAYS AS IDENTITY,
    nome VARCHAR(100) NOT NULL,
    cidade VARCHAR(50) NOT NULL,
    uf VARCHAR(2) NOT NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_graduacao_instituicao PRIMARY KEY (graduacao_instituicao_id),
    CONSTRAINT ck_graduacao_instituicao_uf CHECK (CHAR_LENGTH(uf) = 2)
);
