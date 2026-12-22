package io.github.empty7k.alocahub.dto.vaga;

import java.util.List;
import java.util.UUID;

public record MatchingVagaResponseDTO(
        UUID vagaId,
        String tituloVaga,
        List<MatchProfissionalDTO> candidatos,
        List<MatchProfissionalDTO> colaboradoresDisponiveis
) {
}
