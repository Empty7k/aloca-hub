package io.github.empty7k.alocahub.dto.ai;

import io.github.empty7k.alocahub.dto.vaga.MatchProfissionalDTO;

import java.util.List;
import java.util.UUID;

public record AiAderenciaVagaDTO(
        UUID vagaId,
        String vagaTitulo,
        int minScore,
        boolean candidatosOmitidosPorPermissao,
        List<MatchProfissionalDTO> colaboradores,
        List<MatchProfissionalDTO> candidatos
) {
}
