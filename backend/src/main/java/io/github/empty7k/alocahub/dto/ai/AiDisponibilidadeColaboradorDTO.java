package io.github.empty7k.alocahub.dto.ai;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AiDisponibilidadeColaboradorDTO(
        UUID colaboradorId,
        String colaboradorNome,
        String statusColaborador,
        LocalDate periodoInicio,
        LocalDate periodoFim,
        int ocupacaoAtualAtivaPercentual,
        int picoOcupacaoPeriodoPercentual,
        int capacidadeDisponivelPeriodoPercentual,
        boolean disponivelNoPeriodo,
        List<AiConflitoAlocacaoDTO> alocacoesNoPeriodo
) {
}
