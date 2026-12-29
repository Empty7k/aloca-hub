package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.ai.EntidadeIndexavelEvent;
import io.github.empty7k.alocahub.ai.TipoDocumentoAi;
import io.github.empty7k.alocahub.dto.vaga.VagaRequestDTO;
import io.github.empty7k.alocahub.dto.vaga.VagaResponseDTO;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.mapper.VagaMapper;
import io.github.empty7k.alocahub.repository.CargoRepository;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import io.github.empty7k.alocahub.repository.LinguagemRepository;
import io.github.empty7k.alocahub.repository.TrilhaRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class VagaService {

    private final VagaRepository vagaRepository;
    private final EmpresaRepository empresaRepository;
    private final CargoRepository cargoRepository;
    private final TrilhaRepository trilhaRepository;
    private final LinguagemRepository linguagemRepository;
    private final AuditoriaService auditoriaService;
    private final ApplicationEventPublisher eventPublisher;

    public VagaResponseDTO criar(VagaRequestDTO request) {
        EmpresaEntity empresa = buscarEmpresaAtiva(request.empresaId());
        CargoEntity cargo = buscarCargo(request.cargoId());
        TrilhaEntity trilha = buscarTrilhaOpcional(request.trilhaId());
        LocalDate dataAbertura = request.dataAbertura() != null ? request.dataAbertura() : LocalDate.now();
        validarDatas(dataAbertura, request.dataFechamento());

        VagaEntity vaga = VagaEntity.builder()
                .empresa(empresa)
                .cargo(cargo)
                .trilha(trilha)
                .titulo(request.titulo().strip())
                .descricao(normalizarOpcional(request.descricao()))
                .senioridade(request.senioridade())
                .quantidadePosicoes(request.quantidadePosicoes() != null ? request.quantidadePosicoes() : 1)
                .status(request.status() != null ? request.status() : StatusVaga.ABERTA)
                .dataAbertura(dataAbertura)
                .dataFechamento(request.dataFechamento())
                .linguagens(buscarLinguagens(request.linguagemIds()))
                .build();

        VagaEntity salva = vagaRepository.save(vaga);
        auditoriaService.registrar(AcaoAuditoria.CRIAR, "VAGA", salva.getId().toString(),
                "Vaga criada (status=" + salva.getStatus().name() + ")");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.VAGA, salva.getId(), false));
        return VagaMapper.toResponseDTO(salva);
    }

    @Transactional(readOnly = true)
    public VagaEntity buscarEntidadePorId(UUID id) {
        return vagaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Vaga não encontrada."));
    }

    @Transactional(readOnly = true)
    public VagaResponseDTO buscarPorId(UUID id) {
        return VagaMapper.toResponseDTO(buscarEntidadePorId(id));
    }

    @Transactional(readOnly = true)
    public Page<VagaResponseDTO> listar(
            UUID empresaId,
            StatusVaga status,
            Senioridade senioridade,
            String titulo,
            Pageable pageable) {
        Specification<VagaEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (empresaId != null) {
                predicates.add(cb.equal(root.get("empresa").get("id"), empresaId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (senioridade != null) {
                predicates.add(cb.equal(root.get("senioridade"), senioridade));
            }
            if (titulo != null && !titulo.isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("titulo")),
                        "%" + titulo.strip().toLowerCase(Locale.ROOT) + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return vagaRepository.findAll(spec, pageable).map(VagaMapper::toResponseDTO);
    }

    public VagaResponseDTO atualizar(UUID id, VagaRequestDTO request) {
        VagaEntity vaga = buscarEntidadePorId(id);
        EmpresaEntity empresa = buscarEmpresaAtiva(request.empresaId());
        CargoEntity cargo = buscarCargo(request.cargoId());
        TrilhaEntity trilha = buscarTrilhaOpcional(request.trilhaId());
        LocalDate dataAbertura = request.dataAbertura() != null ? request.dataAbertura() : vaga.getDataAbertura();
        validarDatas(dataAbertura, request.dataFechamento());

        vaga.setEmpresa(empresa);
        vaga.setCargo(cargo);
        vaga.setTrilha(trilha);
        vaga.setTitulo(request.titulo().strip());
        vaga.setDescricao(normalizarOpcional(request.descricao()));
        vaga.setSenioridade(request.senioridade());
        if (request.quantidadePosicoes() != null) {
            vaga.setQuantidadePosicoes(request.quantidadePosicoes());
        }
        if (request.status() != null) {
            vaga.setStatus(request.status());
        }
        vaga.setDataAbertura(dataAbertura);
        vaga.setDataFechamento(request.dataFechamento());
        Set<LinguagemEntity> novasLinguagens = buscarLinguagens(request.linguagemIds());
        if (vaga.getLinguagens() == null) {
            vaga.setLinguagens(novasLinguagens);
        } else {
            vaga.getLinguagens().retainAll(novasLinguagens);
            vaga.getLinguagens().addAll(novasLinguagens);
        }

        VagaEntity salva = vagaRepository.saveAndFlush(vaga);
        auditoriaService.registrar(AcaoAuditoria.ATUALIZAR, "VAGA", id.toString(),
                "Vaga atualizada (status=" + salva.getStatus().name() + ")");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.VAGA, salva.getId(), false));
        return VagaMapper.toResponseDTO(salva);
    }

    public VagaResponseDTO fechar(UUID id) {
        VagaEntity vaga = buscarEntidadePorId(id);
        if (vaga.getStatus() == StatusVaga.FECHADA || vaga.getStatus() == StatusVaga.CANCELADA) {
            throw new RequisicaoInvalidaException("A vaga já está fechada ou cancelada.");
        }
        LocalDate fechamento = LocalDate.now();
        if (fechamento.isBefore(vaga.getDataAbertura())) {
            fechamento = vaga.getDataAbertura();
        }
        vaga.setStatus(StatusVaga.FECHADA);
        vaga.setDataFechamento(fechamento);

        VagaEntity salva = vagaRepository.save(vaga);
        auditoriaService.registrar(AcaoAuditoria.ENCERRAR, "VAGA", id.toString(), "Vaga fechada.");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.VAGA, salva.getId(), false));
        return VagaMapper.toResponseDTO(salva);
    }

    public void excluir(UUID id) {
        VagaEntity vaga = buscarEntidadePorId(id);
        vagaRepository.delete(vaga);
        auditoriaService.registrar(AcaoAuditoria.EXCLUIR, "VAGA", id.toString(), "Vaga excluída logicamente.");
        eventPublisher.publishEvent(new EntidadeIndexavelEvent(TipoDocumentoAi.VAGA, id, true));
    }

    private EmpresaEntity buscarEmpresaAtiva(UUID empresaId) {
        EmpresaEntity empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada."));
        if (!empresa.isAtiva()) {
            throw new RequisicaoInvalidaException("Não é possível gerenciar vagas para uma empresa inativa.");
        }
        return empresa;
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

    private void validarDatas(LocalDate abertura, LocalDate fechamento) {
        if (fechamento != null && fechamento.isBefore(abertura)) {
            throw new RequisicaoInvalidaException("A data de fechamento não pode ser anterior à data de abertura.");
        }
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }
}
