package io.github.empty7k.alocahub.dto.candidatura;

import io.github.empty7k.alocahub.enums.EtapaProcessoSeletivo;

import java.time.LocalDateTime;
import java.util.UUID;

public record CandidaturaResponseDTO(
        UUID id,
        UUID vagaId,
        UUID candidatoId,
        EtapaProcessoSeletivo etapa,
        String observacoes,
        LocalDateTime dataCandidatura
) {
}
