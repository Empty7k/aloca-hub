package io.github.empty7k.alocahub.usecase.trilha;

import org.springframework.stereotype.Component;

import io.github.empty7k.alocahub.dto.trilha.TrilhaRequestDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaResponseDTO;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.mapper.TrilhaMapper;
import io.github.empty7k.alocahub.service.TrilhaService;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AtualizarTrilhaUseCase {
    private final TrilhaService trilhaService;

    public TrilhaResponseDTO executar(Integer id, TrilhaRequestDTO request){
            TrilhaEntity trilhaAtualizada = trilhaService.atualizar(id, TrilhaMapper.toEntity(request));
            return TrilhaMapper.toTrilhaResponseDTO(trilhaAtualizada);
    }
}
