package io.github.empty7k.alocahub.dto.dashboard;

import java.util.List;
import java.util.Map;

public record DashboardResumoResponseDTO(
        long empresasAtivas,
        long candidatosAtivos,
        long colaboradoresAtivos,
        long colaboradoresDisponiveis,
        long colaboradoresAlocados,
        double taxaOcupacaoPercentual,
        long vagasAbertas,
        long alocacoesAtivas,
        long alocacoesPlanejadas,
        Map<String, Long> colaboradoresPorSenioridade,
        Map<String, Long> candidatosPorStatus,
        List<AlocacaoVencendoDTO> alocacoesProximasVencimento,
        long colaboradoresParcialmenteAlocados,
        long colaboradoresTotalmenteAlocados
) {
}
