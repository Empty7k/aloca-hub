package io.github.empty7k.alocahub.dto.candidato;

import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CandidatoRequestDTO(
        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Informe um e-mail válido")
        @Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres")
        String email,

        @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres")
        String telefone,

        @Size(max = 255, message = "A URL do LinkedIn deve ter no máximo 255 caracteres")
        @Pattern(
                regexp = "^(\\s*|https?://\\S+)$",
                message = "A URL do LinkedIn deve começar com http:// ou https://"
        )
        String linkedinUrl,

        @NotNull(message = "A senioridade é obrigatória")
        Senioridade senioridade,

        StatusCandidato status,

        Integer trilhaId,
        Integer cursoId,
        Integer instituicaoId,
        Set<Integer> linguagemIds,
        String observacoes
) {
}
