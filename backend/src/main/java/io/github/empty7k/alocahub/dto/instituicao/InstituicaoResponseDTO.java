package io.github.empty7k.alocahub.dto.instituicao;

public record InstituicaoResponseDTO(
        Integer id,
        String nome,
        String cidade,
        String uf
) {
}
