package io.github.empty7k.alocahub.usecase.instituicao;

import io.github.empty7k.alocahub.dto.instituicao.InstituicaoResponseDTO;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.mapper.InstituicaoMapper;
import io.github.empty7k.alocahub.service.InstituicaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListarInstituicoesUseCase {

    private final InstituicaoService instituicaoService;

    public Page<InstituicaoResponseDTO> executar(String nome, Pageable pageable) {
        Page<InstituicaoEntity> instituicoes = instituicaoService.listar(nome, pageable);
        return instituicoes.map(InstituicaoMapper::toResponseDTO);
    }
}
