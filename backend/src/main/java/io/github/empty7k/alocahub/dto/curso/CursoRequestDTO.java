package io.github.empty7k.alocahub.dto.curso;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CursoRequestDTO (
        @NotBlank(message = "O campo nome é obrigatório")
        @Size(min = 1, max = 100, message = "O campo nome deve ter entre 1 e 100 caracteres")
        String nome
){}
