package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.CursoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CursoService {

    private final CursoRepository cursoRepository;

    @Transactional (readOnly = true)
    public CursoEntity buscarPorId(Integer id){
        return cursoRepository.findByIdAndDataExclusaoIsNull(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso de graduação não encontrado."));
    }

    public CursoEntity criar(CursoEntity curso) {
        String nome = curso.getNome().trim();
        if (cursoRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoJaExisteException("Curso " + nome + " já existente");
        }

        curso.setNome(nome);
        return cursoRepository.save(curso);
    }

}