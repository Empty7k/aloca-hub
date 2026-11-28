package io.github.empty7k.alocahub.usecase.instituicao;

import io.github.empty7k.alocahub.dto.instituicao.InstituicaoResponseDTO;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.mapper.InstituicaoMapper;
import io.github.empty7k.alocahub.service.InstituicaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConsultarInstituicaoPorIdUseCase {

    private final InstituicaoService instituicaoService;

    public InstituicaoResponseDTO executar(Integer id) {
        InstituicaoEntity instituicao = instituicaoService.buscarPorId(id);
        return InstituicaoMapper.toResponseDTO(instituicao);
    }
}
