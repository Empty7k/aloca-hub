package io.github.empty7k.alocahub.dto.candidato;

import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;

import java.util.List;
import java.util.UUID;

public record CandidatoResponseDTO(
        UUID id,
        String nome,
        String email,
        String telefone,
        String linkedinUrl,
        Senioridade senioridade,
        StatusCandidato status,
        Integer trilhaId,
        Integer cursoId,
        Integer instituicaoId,
        List<Integer> linguagemIds,
        String observacoes
) {
}
