package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class LinguagemService {

    private final LinguagemRepository linguagemRepository;

    @Transactional(readOnly = true)
    public LinguagemEntity buscarPorId(Integer id) {
        return linguagemRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Linguagem de programação não encontrada."));
    }

    @Transactional(readOnly = true)
    public Page<LinguagemEntity> listar(Pageable pageable) {
        return linguagemRepository.listarAtivas(pageable);
    }

    public LinguagemEntity criar(LinguagemEntity linguagem) {
        String nome = linguagem.getNome().trim();

        if (linguagemRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoJaExisteException("Linguagem de programação " + nome + " já existente");
        }

        linguagem.setNome(nome);

        return linguagemRepository.save(linguagem);
    }

    public LinguagemEntity atualizar(Integer id, LinguagemEntity linguagem) {
        String nome = linguagem.getNome().trim();

        LinguagemEntity linguagemExistente = buscarPorId(id);

        if (linguagemRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RecursoJaExisteException("Linguagem de programação " + nome + " já existente");
        }

        linguagemExistente.setNome(nome);
        return linguagemRepository.save(linguagemExistente);
    }

    public void excluir(Integer id) {
        LinguagemEntity linguagem = buscarPorId(id);
        linguagemRepository.delete(linguagem);
    }
}
