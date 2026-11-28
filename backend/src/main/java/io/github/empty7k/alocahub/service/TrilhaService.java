package io.github.empty7k.alocahub.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class TrilhaService {

    private final TrilhaRepository trilhaRepository;

    @Transactional (readOnly = true)
    public TrilhaEntity buscarPorId(Integer id){
        return trilhaRepository.findByIdAndDataExclusaoIsNull(id)
            .orElseThrow(()
            -> new RecursoNaoEncontradoException("Trilha não encontrada"));
    }

    public TrilhaEntity criar(TrilhaEntity trilha){
        String nome = trilha.getNome().trim();
        String descricao = trilha.getDescricao().trim();

        if (trilhaRepository.existsByNomeIgnoreCase(nome)){
            throw new RecursoJaExisteException("Trilha " + nome + " já existe");
        }

        trilha.setDescricao(descricao);
        trilha.setNome(nome);

        return trilhaRepository.save(trilha);
    }

    public TrilhaEntity atualizar(Integer id, TrilhaEntity trilha){
        TrilhaEntity trilhaExistente = buscarPorId(id);

        if (trilhaRepository.existsByNomeIgnoreCaseAndIdNot(trilha.getNome().trim(), id)){
            throw new RecursoJaExisteException("Trilha " + trilha.getNome() + " já existe");
        }

        String nome = trilha.getNome().trim();
        String descricao =trilha.getDescricao().trim();

        trilhaExistente.setNome(nome);
        trilhaExistente.setDescricao(descricao);

        return trilhaRepository.save(trilhaExistente);
    }
}
