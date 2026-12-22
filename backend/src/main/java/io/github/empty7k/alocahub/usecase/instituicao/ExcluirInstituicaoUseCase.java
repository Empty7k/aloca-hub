package io.github.empty7k.alocahub.usecase.instituicao;

import io.github.empty7k.alocahub.service.InstituicaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ExcluirInstituicaoUseCase {

    private final InstituicaoService instituicaoService;

    public void executar(Integer id) {
        instituicaoService.excluir(id);
    }
}
