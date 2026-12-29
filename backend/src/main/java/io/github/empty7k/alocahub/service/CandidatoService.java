package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.ai.EntidadeIndexavelEvent;
import io.github.empty7k.alocahub.ai.TipoDocumentoAi;
import io.github.empty7k.alocahub.dto.candidato.CandidatoRequestDTO;
import io.github.empty7k.alocahub.dto.candidato.CandidatoResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.CursoEntity;
import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.mapper.CandidatoMapper;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.CursoRepository;
import io.github.empty7k.alocahub.repository.InstituicaoRepository;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidatoService {

    private final CandidatoRepository candidatoRepository;
    private final TrilhaRepository trilhaRepository;
    private final CursoRepository cursoRepository;
    private final InstituicaoRepository instituicaoRepository;
    private final LinguagemRepository linguagemRepository;
    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;

    public CandidatoResponseDTO criar(CandidatoRequestDTO request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (candidatoRepository.existsByEmailIgnoreCase(email)) {
            throw new RecursoJaExisteException("Candidato já cadastrado com este e-mail.");
        }

        CandidatoEntity candidato = CandidatoEntity.builder()
                .nome(request.nome().strip())
                .email(email)
                .telefone(normalizarOpcional(request.telefone()))
                .linkedinUrl(normalizarOpcional(request.linkedinUrl()))
                .senioridade(request.senioridade())
                .status(request.status() != null ? request.status() : StatusCandidato.EM_ANALISE)
                .trilha(buscarTrilhaOpcional(request.trilhaId()))
                .curso(buscarCursoOpcional(request.cursoId()))
                .instituicao(buscarInstituicaoOpcional(request.instituicaoId()))
                .linguagens(buscarLinguagens(request.linguagemIds()))
                .observacoes(normalizarOpcional(request.observacoes()))
                .build();

        CandidatoEntity salvo = candidatoRepository.save(candidato);
        auditoriaService.registrar(AcaoAuditoria.CRIAR, "CANDIDATO", salvo.getId().toString(),
                "Candidato cadastrado (status=" + salvo.getStatus().name() + ")");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.CANDIDATO, salvo.getId(), false));
        return CandidatoMapper.toResponseDTO(salvo);
    }

    @Transactional(readOnly = true)
    public CandidatoEntity buscarEntidadePorId(UUID id) {
        return candidatoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Candidato não encontrado."));
    }

    @Transactional(readOnly = true)
    public CandidatoResponseDTO buscarPorId(UUID id) {
        return CandidatoMapper.toResponseDTO(buscarEntidadePorId(id));
    }

    @Transactional(readOnly = true)
    public Page<CandidatoResponseDTO> listar(String nome, StatusCandidato status, Pageable pageable) {
        boolean temNome = nome != null && !nome.isBlank();
        Page<CandidatoEntity> page;
        if (temNome && status != null) {
            page = candidatoRepository.listarAtivosPorNomeEStatus(nome.strip(), status, pageable);
        } else if (temNome) {
            page = candidatoRepository.listarAtivosPorNome(nome.strip(), pageable);
        } else if (status != null) {
            page = candidatoRepository.listarAtivosPorStatus(status, pageable);
        } else {
            page = candidatoRepository.listarAtivos(pageable);
        }
        return page.map(CandidatoMapper::toResponseDTO);
    }

    public CandidatoResponseDTO atualizar(UUID id, CandidatoRequestDTO request) {
        CandidatoEntity candidato = buscarEntidadePorId(id);
        String email = request.email().strip().toLowerCase(Locale.ROOT);

        if (candidatoRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new RecursoJaExisteException("Candidato já cadastrado com este e-mail.");
        }

        candidato.setNome(request.nome().strip());
        candidato.setEmail(email);
        candidato.setTelefone(normalizarOpcional(request.telefone()));
        candidato.setLinkedinUrl(normalizarOpcional(request.linkedinUrl()));
        candidato.setSenioridade(request.senioridade());
        if (request.status() != null) {
            candidato.setStatus(request.status());
        }
        candidato.setTrilha(buscarTrilhaOpcional(request.trilhaId()));
        candidato.setCurso(buscarCursoOpcional(request.cursoId()));
        candidato.setInstituicao(buscarInstituicaoOpcional(request.instituicaoId()));
        Set<LinguagemEntity> novasLinguagens = buscarLinguagens(request.linguagemIds());
        if (candidato.getLinguagens() == null) {
            candidato.setLinguagens(novasLinguagens);
        } else {
            candidato.getLinguagens().retainAll(novasLinguagens);
            candidato.getLinguagens().addAll(novasLinguagens);
        }
        candidato.setObservacoes(normalizarOpcional(request.observacoes()));

        CandidatoEntity salvo = candidatoRepository.saveAndFlush(candidato);
        auditoriaService.registrar(AcaoAuditoria.ATUALIZAR, "CANDIDATO", id.toString(),
                "Candidato atualizado (status=" + salvo.getStatus().name() + ")");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.CANDIDATO, salvo.getId(), false));
        return CandidatoMapper.toResponseDTO(salvo);
    }

    public void excluir(UUID id) {
        CandidatoEntity candidato = buscarEntidadePorId(id);
        candidatoRepository.delete(candidato);
        auditoriaService.registrar(AcaoAuditoria.EXCLUIR, "CANDIDATO", id.toString(), "Candidato excluído logicamente.");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.CANDIDATO, id, true));
    }

    private TrilhaEntity buscarTrilhaOpcional(Integer trilhaId) {
        if (trilhaId == null) {
            return null;
        }
        return trilhaRepository.findById(trilhaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Trilha de desenvolvimento não encontrada."));
    }

    private CursoEntity buscarCursoOpcional(Integer cursoId) {
        if (cursoId == null) {
            return null;
        }
        return cursoRepository.findById(cursoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso de graduação não encontrado."));
    }

    private InstituicaoEntity buscarInstituicaoOpcional(Integer instituicaoId) {
        if (instituicaoId == null) {
            return null;
        }
        return instituicaoRepository.findById(instituicaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Instituição de ensino não encontrada."));
    }

    private Set<LinguagemEntity> buscarLinguagens(Set<Integer> linguagemIds) {
        if (linguagemIds == null || linguagemIds.isEmpty()) {
            return new HashSet<>();
        }
        Set<LinguagemEntity> linguagens = new HashSet<>(linguagemRepository.findAllById(linguagemIds));
        if (linguagens.size() != linguagemIds.size()) {
            throw new RecursoNaoEncontradoException("Uma ou mais linguagens de programação não foram encontradas.");
        }
        return linguagens;
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }
}
