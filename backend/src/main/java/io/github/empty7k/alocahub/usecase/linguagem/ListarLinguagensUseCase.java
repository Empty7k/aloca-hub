package io.github.empty7k.alocahub.usecase.linguagem;

import io.github.empty7k.alocahub.dto.linguagem.LinguagemResponseDTO;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.mapper.LinguagemMapper;
import io.github.empty7k.alocahub.service.LinguagemService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListarLinguagensUseCase {

    private final LinguagemService linguagemService;

    public Page<LinguagemResponseDTO> executar(Pageable pageable) {
        Page<LinguagemEntity> linguagens = linguagemService.listar(pageable);

        return linguagens.map(LinguagemMapper::toLinguagemResponseDTO);
    }
}
