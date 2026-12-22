--liquibase formatted sql

--changeset aloca-hub:018-criacao-tabela-vaga
CREATE TABLE vaga (
    vaga_id UUID DEFAULT gen_random_uuid(),
    empresa_id UUID NOT NULL,
    cargo_id INTEGER NOT NULL,
    trilha_id INTEGER NULL,
    titulo VARCHAR(120) NOT NULL,
    descricao TEXT NULL,
    senioridade VARCHAR(20) NOT NULL,
    quantidade_posicoes INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ABERTA',
    data_abertura DATE NOT NULL DEFAULT CURRENT_DATE,
    data_fechamento DATE NULL,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    criado_por UUID NULL,
    atualizado_por UUID NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_vaga PRIMARY KEY (vaga_id),
    CONSTRAINT fk_vaga_empresa FOREIGN KEY (empresa_id) REFERENCES empresa (empresa_id),
    CONSTRAINT fk_vaga_cargo FOREIGN KEY (cargo_id) REFERENCES cargo (cargo_id),
    CONSTRAINT fk_vaga_trilha FOREIGN KEY (trilha_id) REFERENCES trilha_desenvolvimento (trilha_id),
    CONSTRAINT ck_vaga_senioridade CHECK (
        senioridade IN ('ESTAGIARIO', 'JUNIOR', 'PLENO', 'SENIOR', 'ESPECIALISTA')
    ),
    CONSTRAINT ck_vaga_posicoes CHECK (quantidade_posicoes > 0),
    CONSTRAINT ck_vaga_status CHECK (status IN ('ABERTA', 'EM_ANDAMENTO', 'FECHADA', 'CANCELADA')),
    CONSTRAINT ck_vaga_datas CHECK (data_fechamento IS NULL OR data_fechamento >= data_abertura)
);

CREATE INDEX idx_vaga_empresa_status ON vaga (empresa_id, status);

CREATE TABLE vaga_linguagem (
    vaga_id UUID NOT NULL,
    linguagem_programacao_id INTEGER NOT NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_vaga_linguagem PRIMARY KEY (vaga_id, linguagem_programacao_id),
    CONSTRAINT fk_vaga_linguagem_vaga FOREIGN KEY (vaga_id) REFERENCES vaga (vaga_id),
    CONSTRAINT fk_vaga_linguagem_linguagem FOREIGN KEY (linguagem_programacao_id) REFERENCES linguagem_programacao (linguagem_programacao_id)
);
