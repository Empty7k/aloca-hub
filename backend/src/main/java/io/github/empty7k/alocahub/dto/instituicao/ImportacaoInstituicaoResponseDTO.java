package io.github.empty7k.alocahub.dto.instituicao;

import io.github.empty7k.alocahub.enums.StatusImportacao;

import java.time.LocalDateTime;

public record ImportacaoInstituicaoResponseDTO(
        Integer id,
        String nomeArquivo,
        StatusImportacao status,
        LocalDateTime dataRecebimento,
        LocalDateTime dataInicio,
        LocalDateTime dataFim,
        Integer totalLinhas,
        Integer totalSucesso,
        Integer totalErros
) {
}
