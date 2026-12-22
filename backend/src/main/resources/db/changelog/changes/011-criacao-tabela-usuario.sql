--liquibase formatted sql

--changeset aloca-hub:011-criacao-tabela-usuario
CREATE TABLE usuario (
    usuario_id UUID DEFAULT gen_random_uuid(),
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(20) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_usuario PRIMARY KEY (usuario_id),
    CONSTRAINT ck_usuario_perfil CHECK (perfil IN ('ADMIN', 'RECRUTADOR', 'GESTOR', 'VISUALIZADOR'))
);

CREATE UNIQUE INDEX uk_usuario_email_ativo
    ON usuario (LOWER(email))
    WHERE data_exclusao IS NULL;
