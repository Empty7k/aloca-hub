package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.curso.CursoRequestDTO;
import io.github.empty7k.alocahub.dto.curso.CursoResponseDTO;
import io.github.empty7k.alocahub.entity.CursoEntity;

public final class CursoMapper {

    private CursoMapper() {
    }

    public static CursoEntity toEntity(CursoRequestDTO request) {
        return CursoEntity.builder()
                .nome(request.nome().strip())
                .build();
    }

    public static CursoResponseDTO toResponseDTO(CursoEntity curso) {
        return new CursoResponseDTO(
                curso.getId(),
                curso.getNome()
        );
    }
}
