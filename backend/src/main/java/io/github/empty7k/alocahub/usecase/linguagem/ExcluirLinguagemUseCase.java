package io.github.empty7k.alocahub.usecase.linguagem;

import io.github.empty7k.alocahub.service.LinguagemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExcluirLinguagemUseCase {

    private final LinguagemService linguagemService;

    public void executar(Integer id) {
        linguagemService.excluir(id);
    }
}
