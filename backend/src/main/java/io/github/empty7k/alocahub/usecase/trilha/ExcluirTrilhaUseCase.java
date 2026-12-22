package io.github.empty7k.alocahub.usecase.trilha;

import io.github.empty7k.alocahub.service.TrilhaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExcluirTrilhaUseCase {

    private final TrilhaService trilhaService;

    public void executar(Integer id) {
        trilhaService.excluir(id);
    }
}
