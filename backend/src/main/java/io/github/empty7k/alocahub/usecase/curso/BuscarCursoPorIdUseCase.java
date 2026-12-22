package io.github.empty7k.alocahub.usecase.curso;

import io.github.empty7k.alocahub.dto.curso.CursoResponseDTO;
import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.mapper.CursoMapper;
import io.github.empty7k.alocahub.service.CursoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BuscarCursoPorIdUseCase {

    private final CursoService cursoService;

    public CursoResponseDTO executar(Integer id) {
        CursoEntity curso = cursoService.buscarPorId(id);
        return CursoMapper.toResponseDTO(curso);
    }
}
