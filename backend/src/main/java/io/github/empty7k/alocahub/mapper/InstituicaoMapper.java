package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.instituicao.InstituicaoRequestDTO;
import io.github.empty7k.alocahub.dto.instituicao.InstituicaoResponseDTO;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;

import java.util.Locale;

public final class InstituicaoMapper {

    private InstituicaoMapper() {
    }

    public static InstituicaoEntity toEntity(InstituicaoRequestDTO request) {
        InstituicaoEntity instituicao = new InstituicaoEntity();
        instituicao.setNome(request.nome().strip());
        instituicao.setCidade(request.cidade().strip());
        instituicao.setUf(request.uf().toUpperCase(Locale.ROOT));
        return instituicao;
    }

    public static InstituicaoResponseDTO toResponseDTO(InstituicaoEntity instituicao) {
        return new InstituicaoResponseDTO(
                instituicao.getId(),
                instituicao.getNome(),
                instituicao.getCidade(),
                instituicao.getUf()
        );
    }
}
