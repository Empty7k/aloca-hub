package io.github.empty7k.alocahub.dto.response;

import java.time.OffsetDateTime;

public record ErrorResponseDTO(
        int status,
        String descricaoStatus,
        String mensagem,
        OffsetDateTime dataHora
) {
}
