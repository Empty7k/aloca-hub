package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class InstituicaoService {

    private final InstituicaoRepository instituicaoRepository;

    public InstituicaoEntity criar(InstituicaoEntity instituicao) {
        String nome = instituicao.getNome().strip();
        String cidade = instituicao.getCidade().strip();
        String uf = instituicao.getUf().strip().toUpperCase(Locale.ROOT);

        if (instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase(nome, cidade, uf)) {
            throw new RecursoJaExisteException("Instituição de ensino já existente.");
        }

        instituicao.setNome(nome);
        instituicao.setCidade(cidade);
        instituicao.setUf(uf);
        return instituicaoRepository.save(instituicao);
    }

    @Transactional(readOnly = true)
    public InstituicaoEntity buscarPorId(Integer id) {
        return instituicaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Instituição de ensino não encontrada."));
    }

    @Transactional(readOnly = true)
    public Page<InstituicaoEntity> listar(String nome, Pageable pageable) {
        if (nome == null || nome.isBlank()) {
            return instituicaoRepository.listarAtivos(pageable);
        }
        return instituicaoRepository.listarAtivosPorNome(nome.strip(), pageable);
    }

    public InstituicaoEntity atualizar(Integer id, InstituicaoEntity novosDados) {
        InstituicaoEntity instituicao = buscarPorId(id);
        String nome = novosDados.getNome().strip();
        String cidade = novosDados.getCidade().strip();
        String uf = novosDados.getUf().strip().toUpperCase(Locale.ROOT);

        if (instituicaoRepository.existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCaseAndIdNot(
                nome, cidade, uf, id)) {
            throw new RecursoJaExisteException("Instituição de ensino já existente.");
        }

        instituicao.setNome(nome);
        instituicao.setCidade(cidade);
        instituicao.setUf(uf);
        return instituicaoRepository.save(instituicao);
    }

    public void excluir(Integer id) {
        InstituicaoEntity instituicao = buscarPorId(id);
        instituicaoRepository.delete(instituicao);
    }
}
