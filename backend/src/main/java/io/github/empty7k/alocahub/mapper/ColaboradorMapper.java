package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.colaborador.ColaboradorResponseDTO;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;

import java.util.List;

public final class ColaboradorMapper {

    private ColaboradorMapper() {
    }

    public static ColaboradorResponseDTO toResponseDTO(ColaboradorEntity colaborador) {
        return toResponseDTO(colaborador, 0);
    }

    public static ColaboradorResponseDTO toResponseDTO(ColaboradorEntity colaborador, int ocupacaoAtualPercentual) {
        List<Integer> linguagemIds = colaborador.getLinguagens() == null
                ? List.of()
                : colaborador.getLinguagens().stream()
                        .map(LinguagemEntity::getId)
                        .sorted()
                        .toList();

        return new ColaboradorResponseDTO(
                colaborador.getId(),
                colaborador.getNome(),
                colaborador.getEmailCorporativo(),
                colaborador.getTelefone(),
                colaborador.getCargo() != null ? colaborador.getCargo().getId() : null,
                colaborador.getTrilha() != null ? colaborador.getTrilha().getId() : null,
                colaborador.getCandidatoOrigem() != null ? colaborador.getCandidatoOrigem().getId() : null,
                colaborador.getSenioridade(),
                colaborador.getStatus(),
                colaborador.getDataAdmissao(),
                linguagemIds,
                ocupacaoAtualPercentual
        );
    }
}
