--liquibase formatted sql

--changeset aloca-hub:014-criacao-tabela-colaborador
CREATE TABLE colaborador (
    colaborador_id UUID DEFAULT gen_random_uuid(),
    nome VARCHAR(120) NOT NULL,
    email_corporativo VARCHAR(150) NOT NULL,
    telefone VARCHAR(20) NULL,
    cargo_id INTEGER NOT NULL,
    trilha_id INTEGER NULL,
    candidato_origem_id UUID NULL,
    senioridade VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DISPONIVEL',
    data_admissao DATE NOT NULL,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_colaborador PRIMARY KEY (colaborador_id),
    CONSTRAINT fk_colaborador_cargo
        FOREIGN KEY (cargo_id) REFERENCES cargo (cargo_id),
    CONSTRAINT fk_colaborador_trilha
        FOREIGN KEY (trilha_id) REFERENCES trilha_desenvolvimento (trilha_id),
    CONSTRAINT fk_colaborador_candidato_origem
        FOREIGN KEY (candidato_origem_id) REFERENCES candidato (candidato_id),
    CONSTRAINT ck_colaborador_senioridade CHECK (
        senioridade IN ('ESTAGIARIO', 'JUNIOR', 'PLENO', 'SENIOR', 'ESPECIALISTA')
    ),
    CONSTRAINT ck_colaborador_status CHECK (
        status IN ('DISPONIVEL', 'ALOCADO', 'FERIAS', 'INATIVO')
    )
);

CREATE UNIQUE INDEX uk_colaborador_email_ativo
    ON colaborador (LOWER(email_corporativo))
    WHERE data_exclusao IS NULL;

CREATE TABLE colaborador_linguagem (
    colaborador_id UUID NOT NULL,
    linguagem_programacao_id INTEGER NOT NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_colaborador_linguagem PRIMARY KEY (colaborador_id, linguagem_programacao_id),
    CONSTRAINT fk_colaborador_linguagem_colaborador
        FOREIGN KEY (colaborador_id) REFERENCES colaborador (colaborador_id),
    CONSTRAINT fk_colaborador_linguagem_linguagem
        FOREIGN KEY (linguagem_programacao_id) REFERENCES linguagem_programacao (linguagem_programacao_id)
);
