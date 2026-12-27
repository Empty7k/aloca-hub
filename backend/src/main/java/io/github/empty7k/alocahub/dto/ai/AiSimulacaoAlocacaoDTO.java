package io.github.empty7k.alocahub.dto.ai;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AiSimulacaoAlocacaoDTO(
        boolean viavel,
        boolean requerConfirmacaoManual,
        boolean efetivada,
        UUID colaboradorId,
        String colaboradorNome,
        UUID empresaId,
        String empresaNome,
        String projeto,
        String funcao,
        int percentualDedicacao,
        LocalDate dataInicio,
        LocalDate dataFimPrevista,
        int picoOcupacaoAtualPercentual,
        int picoOcupacaoProjetadoPercentual,
        int capacidadeRestanteAposSimulacaoPercentual,
        List<String> alertas,
        List<AiConflitoAlocacaoDTO> conflitos
) {
}
