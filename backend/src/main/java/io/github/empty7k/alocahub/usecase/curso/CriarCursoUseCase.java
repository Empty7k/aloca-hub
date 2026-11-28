package io.github.empty7k.alocahub.usecase.curso;

import io.github.empty7k.alocahub.dto.curso.CursoRequestDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.mapper.CadastroMapper;
import io.github.empty7k.alocahub.mapper.CursoMapper;
import io.github.empty7k.alocahub.service.CursoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CriarCursoUseCase {

    private final CursoService cursoService;

    public CadastroResponseDTO executar(CursoRequestDTO request) {
        CursoEntity cursoCriado = cursoService.criar(CursoMapper.toEntity(request));

        return CadastroMapper.toCadastroResponseDTO(cursoCriado.getId());
    }
}
