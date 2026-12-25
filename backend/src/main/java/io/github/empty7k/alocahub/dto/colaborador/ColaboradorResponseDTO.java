package io.github.empty7k.alocahub.dto.colaborador;

import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusColaborador;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ColaboradorResponseDTO(
        UUID id,
        String nome,
        String emailCorporativo,
        String telefone,
        Integer cargoId,
        Integer trilhaId,
        UUID candidatoOrigemId,
        Senioridade senioridade,
        StatusColaborador status,
        LocalDate dataAdmissao,
        List<Integer> linguagemIds,
        int ocupacaoAtualPercentual
) {
}
