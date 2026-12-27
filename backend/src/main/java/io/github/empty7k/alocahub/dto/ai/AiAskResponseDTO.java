package io.github.empty7k.alocahub.dto.ai;

import java.util.List;

public record AiAskResponseDTO(
        String resposta,
        boolean fundamentada,
        List<AiFonteDTO> fontes,
        long latenciaMs,
        Integer tokensEntrada,
        Integer tokensSaida,
        Integer tokensTotal,
        List<String> ferramentasAcionadas,
        List<AiSimulacaoAlocacaoDTO> simulacoes
) {
    public AiAskResponseDTO(
            String resposta,
            boolean fundamentada,
            List<AiFonteDTO> fontes,
            long latenciaMs,
            Integer tokensEntrada,
            Integer tokensSaida,
            Integer tokensTotal) {
        this(resposta, fundamentada, fontes, latenciaMs, tokensEntrada, tokensSaida, tokensTotal,
                List.of(), List.of());
    }
}
