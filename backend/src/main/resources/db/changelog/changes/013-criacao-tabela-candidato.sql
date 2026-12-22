--liquibase formatted sql

--changeset aloca-hub:013-criacao-tabela-candidato
CREATE TABLE candidato (
    candidato_id UUID DEFAULT gen_random_uuid(),
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL,
    telefone VARCHAR(20) NULL,
    linkedin_url VARCHAR(255) NULL,
    senioridade VARCHAR(20) NOT NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'EM_ANALISE',
    trilha_id INTEGER NULL,
    graduacao_curso_id INTEGER NULL,
    graduacao_instituicao_id INTEGER NULL,
    observacoes TEXT NULL,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_candidato PRIMARY KEY (candidato_id),
    CONSTRAINT fk_candidato_trilha
        FOREIGN KEY (trilha_id) REFERENCES trilha_desenvolvimento (trilha_id),
    CONSTRAINT fk_candidato_curso
        FOREIGN KEY (graduacao_curso_id) REFERENCES graduacao_curso (graduacao_curso_id),
    CONSTRAINT fk_candidato_instituicao
        FOREIGN KEY (graduacao_instituicao_id) REFERENCES graduacao_instituicao (graduacao_instituicao_id),
    CONSTRAINT ck_candidato_senioridade CHECK (
        senioridade IN ('ESTAGIARIO', 'JUNIOR', 'PLENO', 'SENIOR', 'ESPECIALISTA')
    ),
    CONSTRAINT ck_candidato_status CHECK (
        status IN ('EM_ANALISE', 'ENTREVISTA', 'APROVADO', 'REPROVADO', 'CONTRATADO')
    )
);

CREATE UNIQUE INDEX uk_candidato_email_ativo
    ON candidato (LOWER(email))
    WHERE data_exclusao IS NULL;

CREATE TABLE candidato_linguagem (
    candidato_id UUID NOT NULL,
    linguagem_programacao_id INTEGER NOT NULL,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_candidato_linguagem PRIMARY KEY (candidato_id, linguagem_programacao_id),
    CONSTRAINT fk_candidato_linguagem_candidato
        FOREIGN KEY (candidato_id) REFERENCES candidato (candidato_id),
    CONSTRAINT fk_candidato_linguagem_linguagem
        FOREIGN KEY (linguagem_programacao_id) REFERENCES linguagem_programacao (linguagem_programacao_id)
);
