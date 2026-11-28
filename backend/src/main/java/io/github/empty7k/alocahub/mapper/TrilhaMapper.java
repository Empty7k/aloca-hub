package io.github.empty7k.alocahub.mapper;


import io.github.empty7k.alocahub.dto.trilha.TrilhaRequestDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaResponseDTO;
import io.github.empty7k.alocahub.entity.TrilhaEntity;

public final class TrilhaMapper {

    public static TrilhaResponseDTO toTrilhaResponseDTO(TrilhaEntity trilha){
        return new TrilhaResponseDTO(
            trilha.getId(),
            trilha.getNome(),
            trilha.getDescricao()
        );
    }

    public static TrilhaEntity toEntity(TrilhaRequestDTO request){
        return TrilhaEntity.builder()
                .nome(request.nome())
                .descricao(request.descricao())
                .build();
    }

}
