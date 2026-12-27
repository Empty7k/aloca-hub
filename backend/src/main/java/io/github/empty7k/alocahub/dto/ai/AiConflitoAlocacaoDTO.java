package io.github.empty7k.alocahub.dto.ai;

import java.time.LocalDate;
import java.util.UUID;

public record AiConflitoAlocacaoDTO(
        UUID alocacaoId,
        String empresaNome,
        String projeto,
        String funcao,
        int percentualDedicacao,
        LocalDate dataInicio,
        LocalDate dataFimPrevista,
        String status
) {
}
