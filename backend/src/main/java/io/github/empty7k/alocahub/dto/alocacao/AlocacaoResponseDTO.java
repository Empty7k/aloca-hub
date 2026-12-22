package io.github.empty7k.alocahub.dto.alocacao;

import io.github.empty7k.alocahub.enums.StatusAlocacao;

import java.time.LocalDate;
import java.util.UUID;

public record AlocacaoResponseDTO(
        UUID id,
        UUID colaboradorId,
        UUID empresaId,
        String projeto,
        String funcao,
        Integer percentualDedicacao,
        LocalDate dataInicio,
        LocalDate dataFimPrevista,
        LocalDate dataFimReal,
        StatusAlocacao status,
        String observacoes
) {
}
