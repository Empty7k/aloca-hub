package io.github.empty7k.alocahub.dto.alocacao;

import io.github.empty7k.alocahub.enums.StatusAlocacao;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record AlocacaoRequestDTO(
        @NotNull(message = "O colaborador é obrigatório")
        UUID colaboradorId,

        @NotNull(message = "A empresa é obrigatória")
        UUID empresaId,

        @NotBlank(message = "O projeto é obrigatório")
        @Size(max = 120, message = "O projeto deve ter no máximo 120 caracteres")
        String projeto,

        @NotBlank(message = "A função é obrigatória")
        @Size(max = 80, message = "A função deve ter no máximo 80 caracteres")
        String funcao,

        @NotNull(message = "O percentual de dedicação é obrigatório")
        @Min(value = 1, message = "O percentual de dedicação deve ser no mínimo 1")
        @Max(value = 100, message = "O percentual de dedicação deve ser no máximo 100")
        Integer percentualDedicacao,

        @NotNull(message = "A data de início é obrigatória")
        LocalDate dataInicio,

        LocalDate dataFimPrevista,
        StatusAlocacao status,
        String observacoes
) {
}
