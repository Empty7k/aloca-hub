package io.github.empty7k.alocahub.dto.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record AiSimulacaoAlocacaoRequestDTO(
        @NotNull(message = "O colaboradorId é obrigatório.")
        UUID colaboradorId,

        @NotNull(message = "O empresaId é obrigatório.")
        UUID empresaId,

        @NotBlank(message = "O projeto é obrigatório.")
        @Size(max = 150, message = "O projeto deve ter no máximo 150 caracteres.")
        String projeto,

        @NotBlank(message = "A função é obrigatória.")
        @Size(max = 100, message = "A função deve ter no máximo 100 caracteres.")
        String funcao,

        @NotNull(message = "O percentual de dedicação é obrigatório.")
        @Min(value = 1, message = "O percentual de dedicação deve ser no mínimo 1.")
        @Max(value = 100, message = "O percentual de dedicação deve ser no máximo 100.")
        Integer percentualDedicacao,

        @NotNull(message = "A data de início é obrigatória.")
        LocalDate dataInicio,

        LocalDate dataFimPrevista
) {
}
