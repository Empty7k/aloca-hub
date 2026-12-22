package io.github.empty7k.alocahub.usecase.instituicao;

import io.github.empty7k.alocahub.dto.instituicao.ImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.entity.ImportacaoInstituicaoEntity;
import io.github.empty7k.alocahub.mapper.ImportacaoInstituicaoMapper;
import io.github.empty7k.alocahub.service.ImportacaoInstituicaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
public class ImportarInstituicoesCsvAssincronoUseCase {

    private final ImportacaoInstituicaoService importacaoService;

    public ImportacaoInstituicaoResponseDTO executar(MultipartFile arquivo) {
        ImportacaoInstituicaoEntity importacao = importacaoService.agendarImportacaoAssincrona(arquivo);
        return ImportacaoInstituicaoMapper.toResponseDTO(importacao);
    }
}
