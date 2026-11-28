package io.github.empty7k.alocahub.dto.trilha;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrilhaRequestDTO(
        @NotBlank(message = "O campo nome não pode ser vazio.")
        @Size(max = 20, message = "O campo nome deve ter no máximo 20 caracteres.")
        String nome,

        @NotBlank(message = "O campo descrição não pode ser vazio.")
        @Size(max = 50, message = "O campo descrição não deve ultrapassar 50 caracteres.")
        String descricao
) {
}
