package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.CursoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CursoService {

    private final CursoRepository cursoRepository;

    public CursoEntity criar(CursoEntity curso) {
        String nome = curso.getNome().strip();
        if (cursoRepository.existsByNomeIgnoreCase(nome)) {
            throw new RecursoJaExisteException("Curso de graduação já existente.");
        }
        curso.setNome(nome);
        return cursoRepository.save(curso);
    }

    @Transactional(readOnly = true)
    public CursoEntity buscarPorId(Integer id) {
        return cursoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso de graduação não encontrado."));
    }

    @Transactional(readOnly = true)
    public Page<CursoEntity> listar(String nome, Pageable pageable) {
        if (nome == null || nome.isBlank()) {
            return cursoRepository.listarAtivos(pageable);
        }
        return cursoRepository.listarAtivosPorNome(nome.strip(), pageable);
    }

    public CursoEntity atualizar(Integer id, CursoEntity novosDados) {
        CursoEntity curso = buscarPorId(id);
        String nome = novosDados.getNome().strip();

        if (cursoRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RecursoJaExisteException("Curso de graduação já existente.");
        }

        curso.setNome(nome);
        return cursoRepository.save(curso);
    }

    public void excluir(Integer id) {
        CursoEntity curso = buscarPorId(id);
        cursoRepository.delete(curso);
    }
}
