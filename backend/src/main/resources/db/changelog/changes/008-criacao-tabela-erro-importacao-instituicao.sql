--liquibase formatted sql

--changeset david:008-criacao-tabela-erro-importacao-instituicao

CREATE TABLE erro_importacao_instituicao (
    erro_importacao_id INTEGER GENERATED ALWAYS AS IDENTITY,
    importacao_id INTEGER NOT NULL,
    numero_linha INTEGER NOT NULL,
    descricao TEXT NOT NULL,

    CONSTRAINT pk_erro_importacao_instituicao PRIMARY KEY (erro_importacao_id),
    CONSTRAINT fk_erro_importacao_instituicao_importacao
        FOREIGN KEY (importacao_id) REFERENCES importacao_instituicao (importacao_id),
    CONSTRAINT ck_erro_importacao_instituicao_linha CHECK (numero_linha > 0),
    CONSTRAINT ck_erro_importacao_instituicao_descricao CHECK (descricao ~ '[^[:space:]]')
);

CREATE INDEX idx_erro_importacao_instituicao_importacao_linha
    ON erro_importacao_instituicao (importacao_id, numero_linha);
