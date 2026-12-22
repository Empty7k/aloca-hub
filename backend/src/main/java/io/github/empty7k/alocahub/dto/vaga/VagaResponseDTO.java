package io.github.empty7k.alocahub.dto.vaga;

import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusVaga;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record VagaResponseDTO(
        UUID id,
        UUID empresaId,
        Integer cargoId,
        Integer trilhaId,
        String titulo,
        String descricao,
        Senioridade senioridade,
        Integer quantidadePosicoes,
        StatusVaga status,
        LocalDate dataAbertura,
        LocalDate dataFechamento,
        List<Integer> linguagemIds
) {
}
