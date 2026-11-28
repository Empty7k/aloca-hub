--liquibase formatted sql

--changeset lucas:004-criacao-tabela-graduacao-curso

CREATE TABLE graduacao_curso (
    graduacao_curso_id INTEGER GENERATED ALWAYS AS IDENTITY,
    nome VARCHAR(100) NOT NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_graduacao_curso PRIMARY KEY (graduacao_curso_id),
    CONSTRAINT uk_graduacao_curso_nome UNIQUE (nome)
);