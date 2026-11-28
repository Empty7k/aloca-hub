package io.github.empty7k.alocahub.usecase.linguagem;

import io.github.empty7k.alocahub.dto.linguagem.LinguagemRequestDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.mapper.CadastroMapper;
import io.github.empty7k.alocahub.mapper.LinguagemMapper;
import io.github.empty7k.alocahub.service.LinguagemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CriarLinguagemUseCase {

    private final LinguagemService linguagemService;

    public CadastroResponseDTO executar(LinguagemRequestDTO request) {
        LinguagemEntity linguagemCriada = linguagemService.criar(LinguagemMapper.toEntity(request));

        return CadastroMapper.toCadastroResponseDTO(linguagemCriada.getId());
    }
}
