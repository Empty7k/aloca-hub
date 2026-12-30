--liquibase formatted sql

--changeset aloca-hub:022-expandir-acoes-auditoria-seguranca
ALTER TABLE auditoria_evento DROP CONSTRAINT IF EXISTS ck_auditoria_acao;

ALTER TABLE auditoria_evento
    ADD CONSTRAINT ck_auditoria_acao CHECK (
        acao IN (
            'LOGIN_SUCESSO', 'LOGIN_FALHA', 'TOKEN_REFRESH', 'LOGOUT',
            'CRIAR', 'ATUALIZAR', 'EXCLUIR', 'ALTERAR_SENHA', 'ALTERAR_STATUS', 'ENCERRAR',
            'CONSULTAR_IA', 'REINDEXAR_IA', 'EXECUTAR_FERRAMENTA_IA',
            'ACESSO_NEGADO', 'REUSO_REFRESH_TOKEN'
        )
    );
