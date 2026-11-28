package io.github.empty7k.alocahub.dto.cargo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CargoRequestDTO(

    @NotBlank(message = "O nome do cargo é obrigatório")
    @Size(max = 50, message = "O nome do cargo deve ter no máximo 50 caracteres")
    String nome

) {
}