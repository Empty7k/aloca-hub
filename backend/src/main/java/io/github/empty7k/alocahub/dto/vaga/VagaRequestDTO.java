package io.github.empty7k.alocahub.dto.vaga;

import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusVaga;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public record VagaRequestDTO(
        @NotNull(message = "A empresa é obrigatória")
        UUID empresaId,

        @NotNull(message = "O cargo é obrigatório")
        Integer cargoId,

        Integer trilhaId,

        @NotBlank(message = "O título da vaga é obrigatório")
        @Size(max = 120, message = "O título da vaga deve ter no máximo 120 caracteres")
        String titulo,

        String descricao,

        @NotNull(message = "A senioridade é obrigatória")
        Senioridade senioridade,

        @Min(value = 1, message = "A quantidade de posições deve ser no mínimo 1")
        Integer quantidadePosicoes,

        StatusVaga status,
        LocalDate dataAbertura,
        LocalDate dataFechamento,
        Set<Integer> linguagemIds
) {
}
