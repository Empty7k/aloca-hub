package io.github.empty7k.alocahub.dto.auditoria;

import io.github.empty7k.alocahub.enums.AcaoAuditoria;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditoriaEventoResponseDTO(
        UUID id,
        UUID usuarioId,
        AcaoAuditoria acao,
        String recurso,
        String recursoId,
        String detalhe,
        String ipOrigem,
        LocalDateTime dataEvento
) {
}
