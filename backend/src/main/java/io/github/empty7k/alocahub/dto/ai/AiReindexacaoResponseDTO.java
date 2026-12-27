package io.github.empty7k.alocahub.dto.ai;

public record AiReindexacaoResponseDTO(
        int colaboradoresIndexados,
        int candidatosIndexados,
        int vagasIndexadas,
        int totalDocumentos,
        long duracaoMs
) {
}
