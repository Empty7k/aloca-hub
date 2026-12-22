package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.auditoria.AuditoriaEventoResponseDTO;
import io.github.empty7k.alocahub.entity.AuditoriaEventoEntity;

public final class AuditoriaMapper {

    private AuditoriaMapper() {
    }

    public static AuditoriaEventoResponseDTO toResponseDTO(AuditoriaEventoEntity entity) {
        return new AuditoriaEventoResponseDTO(
                entity.getId(),
                entity.getUsuarioId(),
                entity.getAcao(),
                entity.getRecurso(),
                entity.getRecursoId(),
                entity.getDetalhe(),
                entity.getIpOrigem(),
                entity.getDataEvento()
        );
    }
}
