package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.alocacao.AlocacaoResponseDTO;
import io.github.empty7k.alocahub.entity.AlocacaoEntity;

public final class AlocacaoMapper {

    private AlocacaoMapper() {
    }

    public static AlocacaoResponseDTO toResponseDTO(AlocacaoEntity alocacao) {
        return new AlocacaoResponseDTO(
                alocacao.getId(),
                alocacao.getColaborador().getId(),
                alocacao.getEmpresa().getId(),
                alocacao.getProjeto(),
                alocacao.getFuncao(),
                alocacao.getPercentualDedicacao(),
                alocacao.getDataInicio(),
                alocacao.getDataFimPrevista(),
                alocacao.getDataFimReal(),
                alocacao.getStatus(),
                alocacao.getObservacoes()
        );
    }
}
