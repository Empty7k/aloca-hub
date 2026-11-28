package io.github.empty7k.alocahub.dto.instituicao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record InstituicaoRequestDTO(
        @NotBlank(message = "O nome da instituição é obrigatório")
        @Size(max = 100, message = "O nome da instituição deve ter no máximo 100 caracteres")
        String nome,

        @NotBlank(message = "A cidade é obrigatória")
        @Size(max = 50, message = "A cidade deve ter no máximo 50 caracteres")
        String cidade,

        @NotBlank(message = "A UF é obrigatória")
        @Pattern(regexp = "[A-Za-z]{2}", message = "A UF deve ter exatamente duas letras")
        String uf
) {
}
