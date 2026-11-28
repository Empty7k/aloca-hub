--liquibase formatted sql

--changeset david:007-criacao-tabela-importacao-instituicao

CREATE TABLE importacao_instituicao (
    importacao_id INTEGER GENERATED ALWAYS AS IDENTITY,
    nome_arquivo VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    data_recebimento TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_inicio TIMESTAMP NULL,
    data_fim TIMESTAMP NULL,
    total_linhas INTEGER NOT NULL DEFAULT 0,
    total_sucesso INTEGER NOT NULL DEFAULT 0,
    total_erros INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT pk_importacao_instituicao PRIMARY KEY (importacao_id),
    CONSTRAINT ck_importacao_instituicao_status CHECK (
        status IN ('PENDENTE', 'PROCESSANDO', 'CONCLUIDA', 'FALHA')
    ),
    CONSTRAINT ck_importacao_instituicao_totais CHECK (
        total_linhas >= 0 AND total_sucesso >= 0 AND total_erros >= 0
        AND total_sucesso <= total_linhas - total_erros
    ),
    CONSTRAINT ck_importacao_instituicao_datas CHECK (
        (data_inicio IS NULL OR data_inicio >= data_recebimento)
        AND (data_fim IS NULL OR data_fim >= COALESCE(data_inicio, data_recebimento))
    )
);
