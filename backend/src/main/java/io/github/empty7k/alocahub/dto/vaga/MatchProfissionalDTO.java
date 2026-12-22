package io.github.empty7k.alocahub.dto.vaga;

import io.github.empty7k.alocahub.enums.Senioridade;

import java.util.List;
import java.util.UUID;

public record MatchProfissionalDTO(
        UUID id,
        String nome,
        String tipo,
        Senioridade senioridade,
        Integer trilhaId,
        List<Integer> linguagensEmComum,
        int score
) {
}
