package io.github.empty7k.alocahub.dto.dashboard;

import java.time.LocalDate;
import java.util.UUID;

public record AlocacaoVencendoDTO(
        UUID alocacaoId,
        UUID colaboradorId,
        String colaboradorNome,
        UUID empresaId,
        String empresaNome,
        String projeto,
        LocalDate dataFimPrevista
) {
}
