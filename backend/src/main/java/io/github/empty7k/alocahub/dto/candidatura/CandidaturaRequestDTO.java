package io.github.empty7k.alocahub.dto.candidatura;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CandidaturaRequestDTO(
        @NotNull(message = "A vaga é obrigatória")
        UUID vagaId,

        @NotNull(message = "O candidato é obrigatório")
        UUID candidatoId,

        String observacoes
) {
}
