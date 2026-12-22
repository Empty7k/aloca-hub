package io.github.empty7k.alocahub.usecase.trilha;

import io.github.empty7k.alocahub.dto.trilha.TrilhaResponseDTO;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.mapper.TrilhaMapper;
import io.github.empty7k.alocahub.service.TrilhaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListarTrilhasUseCase {

    private final TrilhaService trilhaService;

    public Page<TrilhaResponseDTO> executar(String nome, Pageable pageable) {
        Page<TrilhaEntity> trilhas = trilhaService.listar(nome, pageable);
        return trilhas.map(TrilhaMapper::toResponseDTO);
    }
}
