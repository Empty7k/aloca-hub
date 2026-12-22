package io.github.empty7k.alocahub.usecase.instituicao;

import io.github.empty7k.alocahub.dto.instituicao.ErroImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.entity.ErroImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.mapper.ImportacaoInstituicaoMapper;
import io.github.empty7k.alocahub.service.ImportacaoInstituicaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListarErrosImportacaoInstituicaoUseCase {

    private final ImportacaoInstituicaoService importacaoService;

    public Page<ErroImportacaoInstituicaoResponseDTO> executar(Integer importacaoId, Pageable pageable) {
        Page<ErroImportacaoInstituicaoEntity> erros = importacaoService.listarErros(importacaoId, pageable);
        return erros.map(ImportacaoInstituicaoMapper::toErroResponseDTO);
    }
}
