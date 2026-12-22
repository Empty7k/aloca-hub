package io.github.empty7k.alocahub.dto.alocacao;

import java.time.LocalDate;

public record EncerrarAlocacaoRequestDTO(
        LocalDate dataFimReal
) {
}
