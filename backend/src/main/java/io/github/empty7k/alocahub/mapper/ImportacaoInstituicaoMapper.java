package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.instituicao.ErroImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.dto.instituicao.ImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.entity.ErroImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.entity.ImportacaoInstituicaoEntity;

public final class ImportacaoInstituicaoMapper {

    private ImportacaoInstituicaoMapper() {
    }

    public static ImportacaoInstituicaoResponseDTO toResponseDTO(ImportacaoInstituicaoEntity entity) {
        return new ImportacaoInstituicaoResponseDTO(
                entity.getId(),
                entity.getNomeArquivo(),
                entity.getStatus(),
                entity.getDataRecebimento(),
                entity.getDataInicio(),
                entity.getDataFim(),
                entity.getTotalLinhas(),
                entity.getTotalSucesso(),
                entity.getTotalErros()
        );
    }

    public static ErroImportacaoInstituicaoResponseDTO toErroResponseDTO(ErroImportacaoInstituicaoEntity entity) {
        return new ErroImportacaoInstituicaoResponseDTO(
                entity.getId(),
                entity.getNumeroLinha(),
                entity.getDescricao()
        );
    }
}
