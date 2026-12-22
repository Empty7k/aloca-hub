package io.github.empty7k.alocahub.dto.colaborador;

import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public record ColaboradorRequestDTO(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres")
        String nome,

        @NotBlank(message = "O e-mail corporativo é obrigatório")
        @Email(message = "Informe um e-mail corporativo válido")
        @Size(max = 150, message = "O e-mail corporativo deve ter no máximo 150 caracteres")
        String emailCorporativo,

        @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres")
        String telefone,

        @NotNull(message = "O cargo é obrigatório")
        Integer cargoId,

        Integer trilhaId,
        UUID candidatoOrigemId,

        @NotNull(message = "A senioridade é obrigatória")
        Senioridade senioridade,

        StatusColaborador status,

        @NotNull(message = "A data de admissão é obrigatória")
        LocalDate dataAdmissao,

        Set<Integer> linguagemIds
) {
}
