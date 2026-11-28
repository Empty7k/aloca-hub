package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InstituicaoService {

    private final InstituicaoRepository instituicaoRepository;

    public InstituicaoEntity criar(InstituicaoEntity instituicao) {
        return instituicaoRepository.save(instituicao);
    }

    public InstituicaoEntity buscarPorId(Integer id) {
        return instituicaoRepository.findByIdAndDataExclusaoIsNull(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Instituição não encontrada com id: " + id));
    }

    @Transactional
    public InstituicaoEntity atualizar(Integer id, InstituicaoEntity novosDados) {
        InstituicaoEntity instituicao = buscarPorId(id);
        instituicao.setNome(novosDados.getNome());
        instituicao.setCidade(novosDados.getCidade());
        instituicao.setUf(novosDados.getUf());
        return instituicaoRepository.save(instituicao);
    }
}
