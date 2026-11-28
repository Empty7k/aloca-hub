package io.github.empty7k.alocahub.usecase.instituicao;

import io.github.empty7k.alocahub.dto.instituicao.InstituicaoRequestDTO;
import io.github.empty7k.alocahub.dto.instituicao.InstituicaoResponseDTO;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.mapper.InstituicaoMapper;
import io.github.empty7k.alocahub.service.InstituicaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AtualizarInstituicaoUseCase {

    private final InstituicaoService instituicaoService;

    public InstituicaoResponseDTO executar(Integer id, InstituicaoRequestDTO request) {
        InstituicaoEntity instituicao = instituicaoService.atualizar(id, InstituicaoMapper.toEntity(request));
        return InstituicaoMapper.toResponseDTO(instituicao);
    }
}
