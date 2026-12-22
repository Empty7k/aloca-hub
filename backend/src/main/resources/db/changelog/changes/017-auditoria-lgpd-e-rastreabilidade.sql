--liquibase formatted sql

--changeset aloca-hub:017-auditoria-lgpd-e-rastreabilidade
ALTER TABLE usuario ADD COLUMN criado_por UUID NULL;
ALTER TABLE usuario ADD COLUMN atualizado_por UUID NULL;

ALTER TABLE empresa ADD COLUMN criado_por UUID NULL;
ALTER TABLE empresa ADD COLUMN atualizado_por UUID NULL;

ALTER TABLE candidato ADD COLUMN criado_por UUID NULL;
ALTER TABLE candidato ADD COLUMN atualizado_por UUID NULL;

ALTER TABLE colaborador ADD COLUMN criado_por UUID NULL;
ALTER TABLE colaborador ADD COLUMN atualizado_por UUID NULL;

ALTER TABLE alocacao ADD COLUMN criado_por UUID NULL;
ALTER TABLE alocacao ADD COLUMN atualizado_por UUID NULL;

CREATE TABLE auditoria_evento (
    auditoria_id UUID DEFAULT gen_random_uuid(),
    usuario_id UUID NULL,
    acao VARCHAR(30) NOT NULL,
    recurso VARCHAR(40) NOT NULL,
    recurso_id VARCHAR(64) NULL,
    detalhe VARCHAR(255) NULL,
    ip_origem VARCHAR(45) NULL,
    data_evento TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_auditoria_evento PRIMARY KEY (auditoria_id),
    CONSTRAINT ck_auditoria_acao CHECK (
        acao IN (
            'LOGIN_SUCESSO', 'LOGIN_FALHA', 'TOKEN_REFRESH', 'LOGOUT',
            'CRIAR', 'ATUALIZAR', 'EXCLUIR', 'ALTERAR_SENHA', 'ALTERAR_STATUS', 'ENCERRAR'
        )
    )
);

CREATE INDEX idx_auditoria_recurso
    ON auditoria_evento (recurso, data_evento DESC);

CREATE INDEX idx_auditoria_usuario
    ON auditoria_evento (usuario_id, data_evento DESC);
