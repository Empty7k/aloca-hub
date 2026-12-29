package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.ai.EntidadeIndexavelEvent;
import io.github.empty7k.alocahub.ai.TipoDocumentoAi;
import io.github.empty7k.alocahub.dto.colaborador.ColaboradorRequestDTO;
import io.github.empty7k.alocahub.dto.colaborador.ColaboradorResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.mapper.ColaboradorMapper;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.CargoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ColaboradorService {

    private final ColaboradorRepository colaboradorRepository;
    private final AlocacaoRepository alocacaoRepository;
    private final CargoRepository cargoRepository;
    private final TrilhaRepository trilhaRepository;
    private final CandidatoRepository candidatoRepository;
    private final LinguagemRepository linguagemRepository;
    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;

    public ColaboradorResponseDTO criar(ColaboradorRequestDTO request) {
        String email = request.emailCorporativo().strip().toLowerCase(Locale.ROOT);
        if (colaboradorRepository.existsByEmailCorporativoIgnoreCase(email)) {
            throw new RecursoJaExisteException("Colaborador já cadastrado com este e-mail corporativo.");
        }

        CargoEntity cargo = buscarCargo(request.cargoId());
        TrilhaEntity trilha = buscarTrilhaOpcional(request.trilhaId());
        CandidatoEntity candidatoOrigem = buscarEAtualizarCandidatoOrigem(request.candidatoOrigemId());

        ColaboradorEntity colaborador = ColaboradorEntity.builder()
                .nome(request.nome().strip())
                .emailCorporativo(email)
                .telefone(normalizarOpcional(request.telefone()))
                .cargo(cargo)
                .trilha(trilha)
                .candidatoOrigem(candidatoOrigem)
                .senioridade(request.senioridade())
                .status(request.status() != null ? request.status() : StatusColaborador.DISPONIVEL)
                .dataAdmissao(request.dataAdmissao())
                .linguagens(buscarLinguagens(request.linguagemIds()))
                .build();

        ColaboradorEntity salvo = colaboradorRepository.save(colaborador);
        auditoriaService.registrar(AcaoAuditoria.CRIAR, "COLABORADOR", salvo.getId().toString(),
                "Colaborador cadastrado (status=" + salvo.getStatus().name() + ")");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.COLABORADOR, salvo.getId(), false));
        return ColaboradorMapper.toResponseDTO(salvo);
    }

    @Transactional(readOnly = true)
    public ColaboradorEntity buscarEntidadePorId(UUID id) {
        return colaboradorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador não encontrado."));
    }

    @Transactional(readOnly = true)
    public ColaboradorResponseDTO buscarPorId(UUID id) {
        ColaboradorEntity entidade = buscarEntidadePorId(id);
        int ocupacao = buscarOcupacoesAtivas(List.of(id)).getOrDefault(id, 0);
        return ColaboradorMapper.toResponseDTO(entidade, ocupacao);
    }

    @Transactional(readOnly = true)
    public Page<ColaboradorResponseDTO> listar(String nome, StatusColaborador status, Pageable pageable) {
        return listar(nome, status, null, null, null, null, pageable);
    }

    @Transactional(readOnly = true)
    public Page<ColaboradorResponseDTO> listar(
            String nome,
            StatusColaborador status,
            Senioridade senioridade,
            Integer cargoId,
            Integer trilhaId,
            Integer linguagemId,
            Pageable pageable) {
        Specification<ColaboradorEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (nome != null && !nome.isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("nome")),
                        "%" + nome.strip().toLowerCase(Locale.ROOT) + "%"));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (senioridade != null) {
                predicates.add(cb.equal(root.get("senioridade"), senioridade));
            }
            if (cargoId != null) {
                predicates.add(cb.equal(root.get("cargo").get("id"), cargoId));
            }
            if (trilhaId != null) {
                predicates.add(cb.equal(root.get("trilha").get("id"), trilhaId));
            }
            if (linguagemId != null) {
                Join<ColaboradorEntity, LinguagemEntity> linguagemJoin = root.join("linguagens");
                predicates.add(cb.equal(linguagemJoin.get("id"), linguagemId));
                if (query != null) {
                    query.distinct(true);
                }
            }
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                query.orderBy(cb.asc(cb.lower(root.get("nome"))));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ColaboradorEntity> page = colaboradorRepository.findAll(spec, pageable);
        List<UUID> ids = page.getContent().stream().map(ColaboradorEntity::getId).toList();
        Map<UUID, Integer> ocupacoes = buscarOcupacoesAtivas(ids);
        return page.map(c -> ColaboradorMapper.toResponseDTO(c, ocupacoes.getOrDefault(c.getId(), 0)));
    }

    public ColaboradorResponseDTO atualizar(UUID id, ColaboradorRequestDTO request) {
        ColaboradorEntity colaborador = buscarEntidadePorId(id);
        String email = request.emailCorporativo().strip().toLowerCase(Locale.ROOT);

        if (colaboradorRepository.existsByEmailCorporativoIgnoreCaseAndIdNot(email, id)) {
            throw new RecursoJaExisteException("Colaborador já cadastrado com este e-mail corporativo.");
        }

        colaborador.setNome(request.nome().strip());
        colaborador.setEmailCorporativo(email);
        colaborador.setTelefone(normalizarOpcional(request.telefone()));
        colaborador.setCargo(buscarCargo(request.cargoId()));
        colaborador.setTrilha(buscarTrilhaOpcional(request.trilhaId()));
        colaborador.setCandidatoOrigem(buscarEAtualizarCandidatoOrigem(request.candidatoOrigemId()));
        colaborador.setSenioridade(request.senioridade());
        if (request.status() != null) {
            colaborador.setStatus(request.status());
        }
        colaborador.setDataAdmissao(request.dataAdmissao());
        Set<LinguagemEntity> novasLinguagens = buscarLinguagens(request.linguagemIds());
        if (colaborador.getLinguagens() == null) {
            colaborador.setLinguagens(novasLinguagens);
        } else {
            colaborador.getLinguagens().retainAll(novasLinguagens);
            colaborador.getLinguagens().addAll(novasLinguagens);
        }

        ColaboradorEntity salvo = colaboradorRepository.saveAndFlush(colaborador);
        auditoriaService.registrar(AcaoAuditoria.ATUALIZAR, "COLABORADOR", id.toString(),
                "Colaborador atualizado (status=" + salvo.getStatus().name() + ")");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.COLABORADOR, salvo.getId(), false));
        return ColaboradorMapper.toResponseDTO(salvo);
    }

    public void excluir(UUID id) {
        ColaboradorEntity colaborador = buscarEntidadePorId(id);
        colaboradorRepository.delete(colaborador);
        auditoriaService.registrar(AcaoAuditoria.EXCLUIR, "COLABORADOR", id.toString(),
                "Colaborador excluído logicamente.");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.COLABORADOR, id, true));
    }

    private CargoEntity buscarCargo(Integer cargoId) {
        return cargoRepository.findById(cargoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cargo não encontrado."));
    }

    private TrilhaEntity buscarTrilhaOpcional(Integer trilhaId) {
        if (trilhaId == null) {
            return null;
        }
        return trilhaRepository.findById(trilhaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Trilha de desenvolvimento não encontrada."));
    }

    private CandidatoEntity buscarEAtualizarCandidatoOrigem(UUID candidatoId) {
        if (candidatoId == null) {
            return null;
        }
        CandidatoEntity candidato = candidatoRepository.findById(candidatoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Candidato de origem não encontrado."));
        candidato.setStatus(StatusCandidato.CONTRATADO);
        candidatoRepository.save(candidato);
        return candidato;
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

    private Map<UUID, Integer> buscarOcupacoesAtivas(List<UUID> colaboradorIds) {
        if (colaboradorIds == null || colaboradorIds.isEmpty()) {
            return Map.of();
        }
        List<Object[]> linhas = alocacaoRepository.somarDedicacaoAtivaPorColaboradores(colaboradorIds);
        if (linhas == null || linhas.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Integer> mapa = new HashMap<>();
        for (Object[] linha : linhas) {
            mapa.put((UUID) linha[0], ((Number) linha[1]).intValue());
        }
        return mapa;
    }
}
