package io.github.empty7k.alocahub.dto.candidatura;

import io.github.empty7k.alocahub.enums.EtapaProcessoSeletivo;
import jakarta.validation.constraints.NotNull;

public record AtualizarEtapaCandidaturaRequestDTO(
        @NotNull(message = "A etapa é obrigatória")
        EtapaProcessoSeletivo etapa,

        String observacoes
) {
}
