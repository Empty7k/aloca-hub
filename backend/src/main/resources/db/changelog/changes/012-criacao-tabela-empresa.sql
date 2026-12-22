--liquibase formatted sql

--changeset aloca-hub:012-criacao-tabela-empresa
CREATE TABLE empresa (
    empresa_id UUID DEFAULT gen_random_uuid(),
    razao_social VARCHAR(150) NOT NULL,
    nome_fantasia VARCHAR(150) NOT NULL,
    cnpj VARCHAR(14) NOT NULL,
    email_contato VARCHAR(150) NOT NULL,
    telefone VARCHAR(20) NULL,
    cidade VARCHAR(50) NOT NULL,
    uf VARCHAR(2) NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    data_exclusao TIMESTAMP NULL,

    CONSTRAINT pk_empresa PRIMARY KEY (empresa_id),
    CONSTRAINT ck_empresa_cnpj CHECK (cnpj ~ '^[0-9]{14}$'),
    CONSTRAINT ck_empresa_uf CHECK (
        uf IN (
            'AC','AL','AP','AM','BA','CE','DF','ES','GO',
            'MA','MT','MS','MG','PA','PB','PR','PE','PI',
            'RJ','RN','RS','RO','RR','SC','SP','SE','TO'
        )
    )
);

CREATE UNIQUE INDEX uk_empresa_cnpj_ativo
    ON empresa (cnpj)
    WHERE data_exclusao IS NULL;
