package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.vaga.VagaResponseDTO;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;

import java.util.List;

public final class VagaMapper {

    private VagaMapper() {
    }

    public static VagaResponseDTO toResponseDTO(VagaEntity vaga) {
        List<Integer> linguagemIds = vaga.getLinguagens() == null
                ? List.of()
                : vaga.getLinguagens().stream()
                        .map(LinguagemEntity::getId)
                        .sorted()
                        .toList();

        return new VagaResponseDTO(
                vaga.getId(),
                vaga.getEmpresa().getId(),
                vaga.getCargo().getId(),
                vaga.getTrilha() != null ? vaga.getTrilha().getId() : null,
                vaga.getTitulo(),
                vaga.getDescricao(),
                vaga.getSenioridade(),
                vaga.getQuantidadePosicoes(),
                vaga.getStatus(),
                vaga.getDataAbertura(),
                vaga.getDataFechamento(),
                linguagemIds
        );
    }
}
