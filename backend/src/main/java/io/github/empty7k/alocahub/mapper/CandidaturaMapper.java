package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.candidatura.CandidaturaResponseDTO;
import io.github.empty7k.alocahub.entity.CandidaturaEntity;

public final class CandidaturaMapper {

    private CandidaturaMapper() {
    }

    public static CandidaturaResponseDTO toResponseDTO(CandidaturaEntity entity) {
        return new CandidaturaResponseDTO(
                entity.getId(),
                entity.getVaga().getId(),
                entity.getCandidato().getId(),
                entity.getEtapa(),
                entity.getObservacoes(),
                entity.getDataCandidatura()
        );
    }
}
