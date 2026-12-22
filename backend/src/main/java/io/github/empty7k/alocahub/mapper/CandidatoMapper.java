package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.candidato.CandidatoResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;

import java.util.List;

public final class CandidatoMapper {

    private CandidatoMapper() {
    }

    public static CandidatoResponseDTO toResponseDTO(CandidatoEntity candidato) {
        List<Integer> linguagemIds = candidato.getLinguagens() == null
                ? List.of()
                : candidato.getLinguagens().stream()
                        .map(LinguagemEntity::getId)
                        .sorted()
                        .toList();

        return new CandidatoResponseDTO(
                candidato.getId(),
                candidato.getNome(),
                candidato.getEmail(),
                candidato.getTelefone(),
                candidato.getLinkedinUrl(),
                candidato.getSenioridade(),
                candidato.getStatus(),
                candidato.getTrilha() != null ? candidato.getTrilha().getId() : null,
                candidato.getCurso() != null ? candidato.getCurso().getId() : null,
                candidato.getInstituicao() != null ? candidato.getInstituicao().getId() : null,
                linguagemIds,
                candidato.getObservacoes()
        );
    }
}
