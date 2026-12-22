package io.github.empty7k.alocahub.usecase.trilha;

import io.github.empty7k.alocahub.dto.trilha.TrilhaResponseDTO;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.mapper.TrilhaMapper;
import io.github.empty7k.alocahub.service.TrilhaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConsultarTrilhaPorIdUseCase {

    private final TrilhaService trilhaService;

    public TrilhaResponseDTO executar(Integer id) {
        TrilhaEntity trilha = trilhaService.buscarPorId(id);
        return TrilhaMapper.toResponseDTO(trilha);
    }
}
