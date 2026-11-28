package io.github.empty7k.alocahub.usecase.linguagem;

import io.github.empty7k.alocahub.dto.linguagem.LinguagemResponseDTO;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.mapper.LinguagemMapper;
import io.github.empty7k.alocahub.service.LinguagemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BuscarLinguagemPorIdUseCase {

    private final LinguagemService linguagemService;

    public LinguagemResponseDTO executar(Integer id) {
        LinguagemEntity linguagemEncontrada =  linguagemService.buscarPorId(id);

        return LinguagemMapper.toLinguagemResponseDTO(linguagemEncontrada);
    }
}
