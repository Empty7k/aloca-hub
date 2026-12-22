package io.github.empty7k.alocahub.usecase.curso;

import io.github.empty7k.alocahub.dto.curso.CursoResponseDTO;
import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.mapper.CursoMapper;
import io.github.empty7k.alocahub.service.CursoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListarCursosUseCase {

    private final CursoService cursoService;

    public Page<CursoResponseDTO> executar(String nome, Pageable pageable) {
        Page<CursoEntity> cursos = cursoService.listar(nome, pageable);
        return cursos.map(CursoMapper::toResponseDTO);
    }
}
