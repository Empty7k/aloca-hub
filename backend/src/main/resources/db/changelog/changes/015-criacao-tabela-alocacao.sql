--liquibase formatted sql

--changeset aloca-hub:015-criacao-tabela-alocacao
CREATE TABLE alocacao (
    alocacao_id UUID DEFAULT gen_random_uuid(),
    colaborador_id UUID NOT NULL,
    empresa_id UUID NOT NULL,
    projeto VARCHAR(120) NOT NULL,
    funcao VARCHAR(80) NOT NULL,
    percentual_dedicacao INTEGER NOT NULL DEFAULT 100,
    data_inicio DATE NOT NULL,
    data_fim_prevista DATE NULL,
    data_fim_real DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ATIVA',
    observacoes TEXT NULL,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_alocacao PRIMARY KEY (alocacao_id),
    CONSTRAINT fk_alocacao_colaborador
        FOREIGN KEY (colaborador_id) REFERENCES colaborador (colaborador_id),
    CONSTRAINT fk_alocacao_empresa
        FOREIGN KEY (empresa_id) REFERENCES empresa (empresa_id),
    CONSTRAINT ck_alocacao_percentual CHECK (percentual_dedicacao BETWEEN 1 AND 100),
    CONSTRAINT ck_alocacao_status CHECK (status IN ('PLANEJADA', 'ATIVA', 'ENCERRADA', 'CANCELADA')),
    CONSTRAINT ck_alocacao_datas CHECK (
        (data_fim_prevista IS NULL OR data_fim_prevista >= data_inicio)
        AND (data_fim_real IS NULL OR data_fim_real >= data_inicio)
    )
);

CREATE INDEX idx_alocacao_colaborador_status
    ON alocacao (colaborador_id, status);

CREATE INDEX idx_alocacao_empresa_status
    ON alocacao (empresa_id, status);
