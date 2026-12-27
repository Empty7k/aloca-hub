package io.github.empty7k.alocahub.dto.ai;

import java.util.Map;

public record AiFonteDTO(
        String documentId,
        String tipo,
        String entidadeId,
        String titulo,
        Double score,
        Map<String, Object> metadados
) {
}
