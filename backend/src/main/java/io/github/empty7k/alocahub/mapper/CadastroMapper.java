package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;

public final class CadastroMapper {

    private CadastroMapper() {
    }

    public static CadastroResponseDTO toCadastroResponseDTO(Integer id) {
        return new CadastroResponseDTO(id);
    }
}
