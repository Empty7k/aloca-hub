package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TrilhaService {

    private final TrilhaRepository trilhaRepository;

    public TrilhaEntity criar(TrilhaEntity trilha) {
        String nome = trilha.getNome().strip();
        String descricao = trilha.getDescricao().strip();

        if (trilhaRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoJaExisteException("Trilha de desenvolvimento já existente.");
        }

        trilha.setNome(nome);
        trilha.setDescricao(descricao);
        return trilhaRepository.save(trilha);
    }

    @Transactional(readOnly = true)
    public TrilhaEntity buscarPorId(Integer id) {
        return trilhaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Trilha de desenvolvimento não encontrada."));
    }

    @Transactional(readOnly = true)
    public Page<TrilhaEntity> listar(String nome, Pageable pageable) {
        if (nome == null || nome.isBlank()) {
            return trilhaRepository.listarAtivos(pageable);
        }
        return trilhaRepository.listarAtivosPorNome(nome.strip(), pageable);
    }

    public TrilhaEntity atualizar(Integer id, TrilhaEntity novosDados) {
        TrilhaEntity trilhaExistente = buscarPorId(id);
        String nome = novosDados.getNome().strip();
        String descricao = novosDados.getDescricao().strip();

        if (trilhaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RecursoJaExisteException("Trilha de desenvolvimento já existente.");
        }

        trilhaExistente.setNome(nome);
        trilhaExistente.setDescricao(descricao);
        return trilhaRepository.save(trilhaExistente);
    }

    public void excluir(Integer id) {
        TrilhaEntity trilha = buscarPorId(id);
        trilhaRepository.delete(trilha);
    }
}
