--liquibase formatted sql

--changeset aloca-hub:010-indices-unicos-parciais-catalogos
ALTER TABLE trilha_desenvolvimento DROP CONSTRAINT uk_trilha_desenvolvimento_nome;
ALTER TABLE linguagem_programacao DROP CONSTRAINT uk_linguagem_programacao_nome;
ALTER TABLE cargo DROP CONSTRAINT uk_cargo_nome;
ALTER TABLE graduacao_curso DROP CONSTRAINT uk_graduacao_curso_nome;

CREATE UNIQUE INDEX uk_trilha_desenvolvimento_nome_ativo
    ON trilha_desenvolvimento (LOWER(nome))
    WHERE data_exclusao IS NULL;

CREATE UNIQUE INDEX uk_linguagem_programacao_nome_ativo
    ON linguagem_programacao (LOWER(nome))
    WHERE data_exclusao IS NULL;

CREATE UNIQUE INDEX uk_cargo_nome_ativo
    ON cargo (LOWER(nome))
    WHERE data_exclusao IS NULL;

CREATE UNIQUE INDEX uk_graduacao_curso_nome_ativo
    ON graduacao_curso (LOWER(nome))
    WHERE data_exclusao IS NULL;

CREATE UNIQUE INDEX uk_graduacao_instituicao_ativa
    ON graduacao_instituicao (LOWER(nome), LOWER(cidade), UPPER(uf))
    WHERE data_exclusao IS NULL;

ALTER TABLE graduacao_instituicao DROP CONSTRAINT ck_graduacao_instituicao_uf;
ALTER TABLE graduacao_instituicao
    ADD CONSTRAINT ck_graduacao_instituicao_uf CHECK (
        uf IN (
            'AC','AL','AP','AM','BA','CE','DF','ES','GO',
            'MA','MT','MS','MG','PA','PB','PR','PE','PI',
            'RJ','RN','RS','RO','RR','SC','SP','SE','TO'
        )
    );
