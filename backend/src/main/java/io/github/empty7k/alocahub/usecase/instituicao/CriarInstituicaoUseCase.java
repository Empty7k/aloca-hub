package io.github.empty7k.alocahub.usecase.instituicao;

import io.github.empty7k.alocahub.dto.instituicao.InstituicaoRequestDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.mapper.CadastroMapper;
import io.github.empty7k.alocahub.mapper.InstituicaoMapper;
import io.github.empty7k.alocahub.service.InstituicaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CriarInstituicaoUseCase {

    private final InstituicaoService instituicaoService;

    public CadastroResponseDTO executar(InstituicaoRequestDTO request) {
        InstituicaoEntity instituicaoCriada = instituicaoService.criar(InstituicaoMapper.toEntity(request));
        return CadastroMapper.toCadastroResponseDTO(instituicaoCriada.getId());
    }
}
