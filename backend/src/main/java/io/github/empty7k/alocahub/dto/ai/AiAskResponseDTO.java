package io.github.empty7k.alocahub.dto.ai;

import java.util.List;

public record AiAskResponseDTO(
        String resposta,
        boolean fundamentada,
        List<AiFonteDTO> fontes,
        long latenciaMs,
        Integer tokensEntrada,
        Integer tokensSaida,
        Integer tokensTotal
) {
}
