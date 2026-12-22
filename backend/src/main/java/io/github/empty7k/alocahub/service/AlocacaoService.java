package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.alocacao.AlocacaoRequestDTO;
import io.github.empty7k.alocahub.dto.alocacao.AlocacaoResponseDTO;
import io.github.empty7k.alocahub.dto.alocacao.EncerrarAlocacaoRequestDTO;
import io.github.empty7k.alocahub.entity.AlocacaoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.mapper.AlocacaoMapper;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AlocacaoService {

    private final AlocacaoRepository alocacaoRepository;
    private final ColaboradorRepository colaboradorRepository;
    private final EmpresaRepository empresaRepository;
    private final AuditoriaService auditoriaService;

    public AlocacaoResponseDTO criar(AlocacaoRequestDTO request) {
        ColaboradorEntity colaborador = buscarColaborador(request.colaboradorId());
        EmpresaEntity empresa = buscarEmpresa(request.empresaId());

        validarElegibilidade(colaborador, empresa);
        validarDatas(request.dataInicio(), request.dataFimPrevista());

        StatusAlocacao status = request.status() != null ? request.status() : StatusAlocacao.ATIVA;
        if (status == StatusAlocacao.ATIVA) {
            int somaAtual = alocacaoRepository.somarPercentualAtivoPorColaborador(colaborador.getId());
            validarDedicacao(somaAtual, request.percentualDedicacao());
        }

        AlocacaoEntity alocacao = AlocacaoEntity.builder()
                .colaborador(colaborador)
                .empresa(empresa)
                .projeto(request.projeto().strip())
                .funcao(request.funcao().strip())
                .percentualDedicacao(request.percentualDedicacao())
                .dataInicio(request.dataInicio())
                .dataFimPrevista(request.dataFimPrevista())
                .status(status)
                .observacoes(normalizarOpcional(request.observacoes()))
                .build();

        AlocacaoEntity salva = alocacaoRepository.save(alocacao);

        if (status == StatusAlocacao.ATIVA) {
            colaborador.setStatus(StatusColaborador.ALOCADO);
            colaboradorRepository.save(colaborador);
        }

        auditoriaService.registrar(AcaoAuditoria.CRIAR, "ALOCACAO", salva.getId().toString(),
                "Alocação criada (status=" + status.name() + ", dedicacao=" + salva.getPercentualDedicacao() + "%)");
        return AlocacaoMapper.toResponseDTO(salva);
    }

    @Transactional(readOnly = true)
    public AlocacaoResponseDTO buscarPorId(UUID id) {
        return AlocacaoMapper.toResponseDTO(buscarEntidadePorId(id));
    }

    @Transactional(readOnly = true)
    public Page<AlocacaoResponseDTO> listar(
            UUID colaboradorId,
            UUID empresaId,
            StatusAlocacao status,
            Pageable pageable) {
        Specification<AlocacaoEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (colaboradorId != null) {
                predicates.add(cb.equal(root.get("colaborador").get("id"), colaboradorId));
            }
            if (empresaId != null) {
                predicates.add(cb.equal(root.get("empresa").get("id"), empresaId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return alocacaoRepository.findAll(spec, pageable).map(AlocacaoMapper::toResponseDTO);
    }

    public AlocacaoResponseDTO atualizar(UUID id, AlocacaoRequestDTO request) {
        AlocacaoEntity alocacao = buscarEntidadePorId(id);
        ColaboradorEntity colaboradorAnterior = alocacao.getColaborador();
        ColaboradorEntity colaborador = buscarColaborador(request.colaboradorId());
        EmpresaEntity empresa = buscarEmpresa(request.empresaId());

        validarElegibilidade(colaborador, empresa);
        validarDatas(request.dataInicio(), request.dataFimPrevista());

        StatusAlocacao novoStatus = request.status() != null ? request.status() : alocacao.getStatus();
        if (novoStatus == StatusAlocacao.ATIVA) {
            int somaOutros = alocacaoRepository.somarPercentualAtivoPorColaboradorExcluindo(colaborador.getId(), id);
            validarDedicacao(somaOutros, request.percentualDedicacao());
        }

        alocacao.setColaborador(colaborador);
        alocacao.setEmpresa(empresa);
        alocacao.setProjeto(request.projeto().strip());
        alocacao.setFuncao(request.funcao().strip());
        alocacao.setPercentualDedicacao(request.percentualDedicacao());
        alocacao.setDataInicio(request.dataInicio());
        alocacao.setDataFimPrevista(request.dataFimPrevista());
        alocacao.setStatus(novoStatus);
        alocacao.setObservacoes(normalizarOpcional(request.observacoes()));

        AlocacaoEntity salva = alocacaoRepository.save(alocacao);

        if (novoStatus == StatusAlocacao.ATIVA) {
            colaborador.setStatus(StatusColaborador.ALOCADO);
            colaboradorRepository.save(colaborador);
        } else {
            liberarColaboradorSeSemAlocacoesAtivas(colaborador);
        }

        if (!colaboradorAnterior.getId().equals(colaborador.getId())) {
            liberarColaboradorSeSemAlocacoesAtivas(colaboradorAnterior);
        }

        auditoriaService.registrar(AcaoAuditoria.ATUALIZAR, "ALOCACAO", id.toString(),
                "Alocação atualizada (status=" + novoStatus.name() + ")");
        return AlocacaoMapper.toResponseDTO(salva);
    }

    public AlocacaoResponseDTO encerrar(UUID id, EncerrarAlocacaoRequestDTO request) {
        AlocacaoEntity alocacao = buscarEntidadePorId(id);
        if (alocacao.getStatus() == StatusAlocacao.ENCERRADA || alocacao.getStatus() == StatusAlocacao.CANCELADA) {
            throw new RequisicaoInvalidaException("A alocação já está encerrada ou cancelada.");
        }

        LocalDate dataFim = (request != null && request.dataFimReal() != null)
                ? request.dataFimReal()
                : LocalDate.now();
        if (dataFim.isBefore(alocacao.getDataInicio())) {
            throw new RequisicaoInvalidaException("A data de encerramento não pode ser anterior à data de início.");
        }

        alocacao.setStatus(StatusAlocacao.ENCERRADA);
        alocacao.setDataFimReal(dataFim);
        AlocacaoEntity salva = alocacaoRepository.save(alocacao);

        liberarColaboradorSeSemAlocacoesAtivas(alocacao.getColaborador());
        auditoriaService.registrar(AcaoAuditoria.ENCERRAR, "ALOCACAO", id.toString(), "Alocação encerrada.");
        return AlocacaoMapper.toResponseDTO(salva);
    }

    public void excluir(UUID id) {
        AlocacaoEntity alocacao = buscarEntidadePorId(id);
        ColaboradorEntity colaborador = alocacao.getColaborador();
        alocacaoRepository.delete(alocacao);
        liberarColaboradorSeSemAlocacoesAtivas(colaborador);
        auditoriaService.registrar(AcaoAuditoria.EXCLUIR, "ALOCACAO", id.toString(), "Alocação excluída logicamente.");
    }

    private AlocacaoEntity buscarEntidadePorId(UUID id) {
        return alocacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alocação não encontrada."));
    }

    private ColaboradorEntity buscarColaborador(UUID id) {
        return colaboradorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador não encontrado."));
    }

    private EmpresaEntity buscarEmpresa(UUID id) {
        return empresaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada."));
    }

    private void validarElegibilidade(ColaboradorEntity colaborador, EmpresaEntity empresa) {
        if (!empresa.isAtiva()) {
            throw new RequisicaoInvalidaException("Não é possível alocar em uma empresa inativa.");
        }
        if (colaborador.getStatus() == StatusColaborador.INATIVO) {
            throw new RequisicaoInvalidaException("Não é possível alocar um colaborador inativo.");
        }
    }

    private void validarDatas(LocalDate dataInicio, LocalDate dataFimPrevista) {
        if (dataFimPrevista != null && dataFimPrevista.isBefore(dataInicio)) {
            throw new RequisicaoInvalidaException("A data fim prevista não pode ser anterior à data de início.");
        }
    }

    private void validarDedicacao(int somaAtual, int novaDedicacao) {
        if (somaAtual + novaDedicacao > 100) {
            throw new RecursoJaExisteException("A dedicação total do colaborador excede 100%.");
        }
    }

    private void liberarColaboradorSeSemAlocacoesAtivas(ColaboradorEntity colaborador) {
        long ativas = alocacaoRepository.countByColaboradorIdAndStatus(colaborador.getId(), StatusAlocacao.ATIVA);
        if (ativas == 0 && colaborador.getStatus() == StatusColaborador.ALOCADO) {
            colaborador.setStatus(StatusColaborador.DISPONIVEL);
            colaboradorRepository.save(colaborador);
        }
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.strip();
    }
}
