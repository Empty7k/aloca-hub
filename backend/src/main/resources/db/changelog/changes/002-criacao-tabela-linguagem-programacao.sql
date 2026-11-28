--liquibase formatted sql

--changeset vinicius:002-criacao-linguagem-programacao

CREATE TABLE linguagem_programacao (
    linguagem_programacao_id INTEGER GENERATED ALWAYS AS IDENTITY,
    nome VARCHAR(30) NOT NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_linguagem_programacao PRIMARY KEY (linguagem_programacao_id),
    CONSTRAINT uk_linguagem_programacao_nome UNIQUE (nome)
);
