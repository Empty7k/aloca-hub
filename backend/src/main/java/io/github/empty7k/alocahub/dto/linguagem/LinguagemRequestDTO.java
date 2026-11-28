package io.github.empty7k.alocahub.dto.linguagem;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LinguagemRequestDTO(
        @NotBlank(message = "O campo nome é obrigatório")
        @Size(min = 1, max = 30, message = "O campo nome deve ter entre 1 e 30 caracteres")
        String nome
) {
}
