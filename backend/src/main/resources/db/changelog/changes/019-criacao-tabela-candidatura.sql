--liquibase formatted sql

--changeset aloca-hub:019-criacao-tabela-candidatura
CREATE TABLE candidatura (
    candidatura_id UUID DEFAULT gen_random_uuid(),
    vaga_id UUID NOT NULL,
    candidato_id UUID NOT NULL,
    etapa VARCHAR(25) NOT NULL DEFAULT 'TRIAGEM',
    observacoes TEXT NULL,
    data_candidatura TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    criado_por UUID NULL,
    atualizado_por UUID NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_candidatura PRIMARY KEY (candidatura_id),
    CONSTRAINT fk_candidatura_vaga FOREIGN KEY (vaga_id) REFERENCES vaga (vaga_id),
    CONSTRAINT fk_candidatura_candidato FOREIGN KEY (candidato_id) REFERENCES candidato (candidato_id),
    CONSTRAINT ck_candidatura_etapa CHECK (
        etapa IN (
            'TRIAGEM', 'ENTREVISTA_RH', 'TESTE_TECNICO', 'ENTREVISTA_TECNICA',
            'PROPOSTA', 'APROVADO', 'REPROVADO', 'DESISTENTE'
        )
    )
);

CREATE UNIQUE INDEX uk_candidatura_vaga_candidato_ativa
    ON candidatura (vaga_id, candidato_id)
    WHERE data_exclusao IS NULL;

CREATE INDEX idx_candidatura_vaga_etapa ON candidatura (vaga_id, etapa);
CREATE INDEX idx_candidatura_candidato ON candidatura (candidato_id);
