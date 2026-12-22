package io.github.empty7k.alocahub.usecase.curso;

import io.github.empty7k.alocahub.service.CursoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExcluirCursoUseCase {

    private final CursoService cursoService;

    public void executar(Integer id) {
        cursoService.excluir(id);
    }
}
