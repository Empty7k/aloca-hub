package io.github.empty7k.alocahub.usecase.linguagem;

import io.github.empty7k.alocahub.dto.linguagem.LinguagemRequestDTO;
import io.github.empty7k.alocahub.dto.linguagem.LinguagemResponseDTO;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.mapper.LinguagemMapper;
import io.github.empty7k.alocahub.service.LinguagemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AtualizarLinguagemUseCase {

    private final LinguagemService linguagemService;

    public LinguagemResponseDTO executar(Integer id, LinguagemRequestDTO request) {
        LinguagemEntity linguagemAtualizada = linguagemService.atualizar(id, LinguagemMapper.toEntity(request));

        return LinguagemMapper.toLinguagemResponseDTO(linguagemAtualizada);
    }
}
