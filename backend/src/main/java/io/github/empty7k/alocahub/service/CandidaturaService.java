package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.candidatura.AtualizarEtapaCandidaturaRequestDTO;
import io.github.empty7k.alocahub.dto.candidatura.CandidaturaRequestDTO;
import io.github.empty7k.alocahub.dto.candidatura.CandidaturaResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.CandidaturaEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.EtapaProcessoSeletivo;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.mapper.CandidaturaMapper;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.CandidaturaRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidaturaService {

    private final CandidaturaRepository candidaturaRepository;
    private final VagaRepository vagaRepository;
    private final CandidatoRepository candidatoRepository;
    private final AuditoriaService auditoriaService;

    public CandidaturaResponseDTO criar(CandidaturaRequestDTO request) {
        VagaEntity vaga = vagaRepository.findById(request.vagaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Vaga não encontrada."));
        if (vaga.getStatus() != StatusVaga.ABERTA && vaga.getStatus() != StatusVaga.EM_ANDAMENTO) {
            throw new RequisicaoInvalidaException("A vaga não está aceitando novas candidaturas.");
        }

        CandidatoEntity candidato = candidatoRepository.findById(request.candidatoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Candidato não encontrado."));
        if (candidato.getStatus() == StatusCandidato.CONTRATADO) {
            throw new RequisicaoInvalidaException("Candidato já contratado não pode iniciar nova candidatura.");
        }

        if (candidaturaRepository.existsByVagaIdAndCandidatoId(vaga.getId(), candidato.getId())) {
            throw new RecursoJaExisteException("O candidato já possui candidatura ativa para esta vaga.");
        }

        if (vaga.getStatus() == StatusVaga.ABERTA) {
            vaga.setStatus(StatusVaga.EM_ANDAMENTO);
            vagaRepository.save(vaga);
        }

        CandidaturaEntity candidatura = CandidaturaEntity.builder()
                .vaga(vaga)
                .candidato(candidato)
                .etapa(EtapaProcessoSeletivo.TRIAGEM)
                .observacoes(normalizarOpcional(request.observacoes()))
                .dataCandidatura(LocalDateTime.now())
                .build();

        CandidaturaEntity salva = candidaturaRepository.save(candidatura);
        auditoriaService.registrar(AcaoAuditoria.CRIAR, "CANDIDATURA", salva.getId().toString(),
                "Candidatura iniciada (etapa=TRIAGEM)");
        return CandidaturaMapper.toResponseDTO(salva);
    }

    @Transactional(readOnly = true)
    public CandidaturaResponseDTO buscarPorId(UUID id) {
        return CandidaturaMapper.toResponseDTO(buscarEntidadePorId(id));
    }

    @Transactional(readOnly = true)
    public Page<CandidaturaResponseDTO> listar(
            UUID vagaId,
            UUID candidatoId,
            EtapaProcessoSeletivo etapa,
            Pageable pageable) {
        Specification<CandidaturaEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (vagaId != null) {
                predicates.add(cb.equal(root.get("vaga").get("id"), vagaId));
            }
            if (candidatoId != null) {
                predicates.add(cb.equal(root.get("candidato").get("id"), candidatoId));
            }
            if (etapa != null) {
                predicates.add(cb.equal(root.get("etapa"), etapa));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return candidaturaRepository.findAll(spec, pageable).map(CandidaturaMapper::toResponseDTO);
    }

    public CandidaturaResponseDTO atualizarEtapa(UUID id, AtualizarEtapaCandidaturaRequestDTO request) {
        CandidaturaEntity candidatura = buscarEntidadePorId(id);
        candidatura.setEtapa(request.etapa());
        if (request.observacoes() != null) {
            candidatura.setObservacoes(normalizarOpcional(request.observacoes()));
        }

        CandidaturaEntity salva = candidaturaRepository.save(candidatura);
        sincronizarStatusCandidato(candidatura.getCandidato(), request.etapa());

        auditoriaService.registrar(AcaoAuditoria.ALTERAR_STATUS, "CANDIDATURA", id.toString(),
                "Etapa alterada para " + request.etapa().name());
        return CandidaturaMapper.toResponseDTO(salva);
    }

    public void excluir(UUID id) {
        CandidaturaEntity candidatura = buscarEntidadePorId(id);
        candidaturaRepository.delete(candidatura);
        auditoriaService.registrar(AcaoAuditoria.EXCLUIR, "CANDIDATURA", id.toString(),
                "Candidatura excluída logicamente.");
    }

    private void sincronizarStatusCandidato(CandidatoEntity candidato, EtapaProcessoSeletivo etapa) {
        if (candidato.getStatus() == StatusCandidato.CONTRATADO) {
            return;
        }
        StatusCandidato novoStatus = switch (etapa) {
            case ENTREVISTA_RH, TESTE_TECNICO, ENTREVISTA_TECNICA, PROPOSTA ->
                    candidato.getStatus() == StatusCandidato.APROVADO ? null : StatusCandidato.ENTREVISTA;
            case APROVADO -> StatusCandidato.APROVADO;
            case REPROVADO -> StatusCandidato.REPROVADO;
            case TRIAGEM, DESISTENTE -> null;
        };
        if (novoStatus != null && novoStatus != candidato.getStatus()) {
            candidato.setStatus(novoStatus);
            candidatoRepository.save(candidato);
        }
    }

    private CandidaturaEntity buscarEntidadePorId(UUID id) {
        return candidaturaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Candidatura não encontrada."));
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }
}
