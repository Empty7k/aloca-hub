package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.linguagem.LinguagemRequestDTO;
import io.github.empty7k.alocahub.dto.linguagem.LinguagemResponseDTO;
import io.github.empty7k.alocahub.entity.LinguagemEntity;

public final class LinguagemMapper {

    private LinguagemMapper() {
    }

    public static LinguagemEntity toEntity(LinguagemRequestDTO request) {
        return LinguagemEntity.builder()
                .nome(request.nome().strip())
                .build();
    }

    public static LinguagemResponseDTO toResponseDTO(LinguagemEntity linguagem) {
        return new LinguagemResponseDTO(
                linguagem.getId(),
                linguagem.getNome()
        );
    }
}
