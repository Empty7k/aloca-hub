package io.github.empty7k.alocahub.usecase.instituicao;

import io.github.empty7k.alocahub.dto.instituicao.ImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.entity.ImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.mapper.ImportacaoInstituicaoMapper;
import io.github.empty7k.alocahub.service.ImportacaoInstituicaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConsultarImportacaoInstituicaoUseCase {

    private final ImportacaoInstituicaoService importacaoService;

    public ImportacaoInstituicaoResponseDTO executar(Integer id) {
        ImportacaoInstituicaoEntity importacao = importacaoService.consultarPorId(id);
        return ImportacaoInstituicaoMapper.toResponseDTO(importacao);
    }
}
