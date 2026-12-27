package io.github.empty7k.alocahub.dto.ai;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AiVerificacaoConflitoDTO(
        UUID colaboradorId,
        String colaboradorNome,
        LocalDate dataInicio,
        LocalDate dataFimPrevista,
        int percentualSolicitado,
        int picoOcupacaoAtualPercentual,
        int picoOcupacaoProjetadoPercentual,
        int capacidadeMaximaDisponivelPercentual,
        boolean possuiConflito,
        List<AiConflitoAlocacaoDTO> alocacoesSobrepostas
) {
}
