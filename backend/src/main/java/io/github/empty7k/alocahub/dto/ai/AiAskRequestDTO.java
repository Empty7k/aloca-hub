package io.github.empty7k.alocahub.dto.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiAskRequestDTO(
        @NotBlank(message = "A pergunta é obrigatória.")
        @Size(max = 1000, message = "A pergunta deve ter no máximo 1000 caracteres.")
        String pergunta,

        String tipo,

        String status,

        @Min(value = 1, message = "topK deve ser no mínimo 1.")
        @Max(value = 10, message = "topK deve ser no máximo 10.")
        Integer topK,

        Boolean habilitarFerramentas
) {
    public AiAskRequestDTO(String pergunta, String tipo, String status, Integer topK) {
        this(pergunta, tipo, status, topK, true);
    }
}
