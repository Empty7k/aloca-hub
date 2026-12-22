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

    public LinguagemEntity criar(LinguagemEntity linguagem) {
        String nome = linguagem.getNome().strip();
        if (linguagemRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoJaExisteException("Linguagem de programação já existente.");
        }
        linguagem.setNome(nome);
        return linguagemRepository.save(linguagem);
    }

    @Transactional(readOnly = true)
    public LinguagemEntity buscarPorId(Integer id) {
        return linguagemRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Linguagem de programação não encontrada."));
    }

    @Transactional(readOnly = true)
    public Page<LinguagemEntity> listar(String nome, Pageable pageable) {
        if (nome == null || nome.isBlank()) {
            return linguagemRepository.listarAtivos(pageable);
        }
        return linguagemRepository.listarAtivosPorNome(nome.strip(), pageable);
    }

    public LinguagemEntity atualizar(Integer id, LinguagemEntity novosDados) {
        LinguagemEntity linguagemExistente = buscarPorId(id);
        String nome = novosDados.getNome().strip();

        if (linguagemRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RecursoJaExisteException("Linguagem de programação já existente.");
        }

        linguagemExistente.setNome(nome);
        return linguagemRepository.save(linguagemExistente);
    }

    public void excluir(Integer id) {
        LinguagemEntity linguagem = buscarPorId(id);
        linguagemRepository.delete(linguagem);
    }
}
