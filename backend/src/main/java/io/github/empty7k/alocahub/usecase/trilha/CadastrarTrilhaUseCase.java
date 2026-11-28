package io.github.empty7k.alocahub.usecase.trilha;

import org.springframework.stereotype.Component;

import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaRequestDTO;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.mapper.CadastroMapper;
import io.github.empty7k.alocahub.mapper.TrilhaMapper;
import io.github.empty7k.alocahub.service.TrilhaService;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class CadastrarTrilhaUseCase {
    private final TrilhaService trilhaService;

    public CadastroResponseDTO executar(TrilhaRequestDTO request){
        TrilhaEntity trilhaCadastrada =
            trilhaService.criar(TrilhaMapper.toEntity(request));
        return CadastroMapper.toCadastroResponseDTO(trilhaCadastrada.getId());
    }
}
