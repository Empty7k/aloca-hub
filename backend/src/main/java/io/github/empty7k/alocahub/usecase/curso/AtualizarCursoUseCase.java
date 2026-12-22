package io.github.empty7k.alocahub.usecase.curso;

import io.github.empty7k.alocahub.dto.curso.CursoRequestDTO;
import io.github.empty7k.alocahub.dto.curso.CursoResponseDTO;
import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.mapper.CursoMapper;
import io.github.empty7k.alocahub.service.CursoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AtualizarCursoUseCase {

    private final CursoService cursoService;

    public CursoResponseDTO executar(Integer id, CursoRequestDTO request) {
        CursoEntity curso = cursoService.atualizar(id, CursoMapper.toEntity(request));
        return CursoMapper.toResponseDTO(curso);
    }
}
