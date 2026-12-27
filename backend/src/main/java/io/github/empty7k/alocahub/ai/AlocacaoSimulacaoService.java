package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiConflitoAlocacaoDTO;
import io.github.empty7k.alocahub.dto.ai.AiDisponibilidadeColaboradorDTO;
import io.github.empty7k.alocahub.dto.ai.AiSimulacaoAlocacaoDTO;
import io.github.empty7k.alocahub.dto.ai.AiVerificacaoConflitoDTO;
import io.github.empty7k.alocahub.entity.AlocacaoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AlocacaoSimulacaoService {

    private static final LocalDate FIM_ABERTO = LocalDate.of(9999, 12, 31);

    private final AlocacaoRepository alocacaoRepository;
    private final ColaboradorRepository colaboradorRepository;
    private final EmpresaRepository empresaRepository;

    public AiDisponibilidadeColaboradorDTO consultarDisponibilidade(
            UUID colaboradorId,
            LocalDate inicio,
            LocalDate fim) {
        ColaboradorEntity colaborador = buscarColaborador(colaboradorId);
        LocalDate periodoInicio = inicio != null ? inicio : LocalDate.now();
        LocalDate periodoFim = fim != null ? fim : periodoInicio.plusDays(30);
        validarDatas(periodoInicio, periodoFim);

        List<AlocacaoEntity> alocacoesPeriodo = alocacaoRepository.findConflitantesPorPeriodo(
                colaborador.getId(), periodoInicio, fimEfetivo(periodoFim));

        int ocupacaoAtualAtiva = buscarOcupacaoAtivaAtual(colaborador.getId());
        int picoPeriodo = calcularPicoOcupacao(alocacoesPeriodo, periodoInicio, periodoFim, 0);
        int capacidadeDisponivel = Math.max(0, 100 - picoPeriodo);
        boolean disponivel = colaborador.getStatus() != StatusColaborador.INATIVO && capacidadeDisponivel > 0;

        return new AiDisponibilidadeColaboradorDTO(
                colaborador.getId(),
                colaborador.getNome(),
                colaborador.getStatus().name(),
                periodoInicio,
                periodoFim,
                ocupacaoAtualAtiva,
                picoPeriodo,
                capacidadeDisponivel,
                disponivel,
                mapearAlocacoes(alocacoesPeriodo)
        );
    }

    public AiVerificacaoConflitoDTO verificarConflitos(
            UUID colaboradorId,
            LocalDate inicio,
            LocalDate fimPrevisto,
            int percentualDedicacao) {
        validarPercentual(percentualDedicacao);
        if (inicio == null) {
            throw new RequisicaoInvalidaException("A data de início é obrigatória para verificar conflitos.");
        }
        validarDatas(inicio, fimPrevisto);
        ColaboradorEntity colaborador = buscarColaborador(colaboradorId);

        List<AlocacaoEntity> sobrepostas = alocacaoRepository.findConflitantesPorPeriodo(
                colaborador.getId(), inicio, fimEfetivo(fimPrevisto));

        int picoAtual = calcularPicoOcupacao(sobrepostas, inicio, fimPrevisto, 0);
        int picoProjetado = calcularPicoOcupacao(sobrepostas, inicio, fimPrevisto, percentualDedicacao);
        int capacidadeDisponivel = Math.max(0, 100 - picoAtual);
        boolean possuiConflito = picoProjetado > 100;

        return new AiVerificacaoConflitoDTO(
                colaborador.getId(),
                colaborador.getNome(),
                inicio,
                fimPrevisto,
                percentualDedicacao,
                picoAtual,
                picoProjetado,
                capacidadeDisponivel,
                possuiConflito,
                mapearAlocacoes(sobrepostas)
        );
    }

    public AiSimulacaoAlocacaoDTO simularAlocacao(
            UUID colaboradorId,
            UUID empresaId,
            String projeto,
            String funcao,
            int percentualDedicacao,
            LocalDate inicio,
            LocalDate fimPrevisto) {
        if (projeto == null || projeto.isBlank()) {
            throw new RequisicaoInvalidaException("O projeto é obrigatório para simular a alocação.");
        }
        if (funcao == null || funcao.isBlank()) {
            throw new RequisicaoInvalidaException("A função é obrigatória para simular a alocação.");
        }
        if (inicio == null) {
            throw new RequisicaoInvalidaException("A data de início é obrigatória para simular a alocação.");
        }
        validarPercentual(percentualDedicacao);
        validarDatas(inicio, fimPrevisto);

        ColaboradorEntity colaborador = buscarColaborador(colaboradorId);
        EmpresaEntity empresa = buscarEmpresa(empresaId);

        List<AlocacaoEntity> sobrepostas = alocacaoRepository.findConflitantesPorPeriodo(
                colaborador.getId(), inicio, fimEfetivo(fimPrevisto));

        int picoAtual = calcularPicoOcupacao(sobrepostas, inicio, fimPrevisto, 0);
        int picoProjetado = calcularPicoOcupacao(sobrepostas, inicio, fimPrevisto, percentualDedicacao);
        int capacidadeRestante = Math.max(0, 100 - picoProjetado);

        List<String> alertas = new ArrayList<>();
        boolean viavel = true;

        if (!empresa.isAtiva()) {
            viavel = false;
            alertas.add("Empresa inativa: não é permitido efetivar alocação para esta empresa.");
        }
        if (colaborador.getStatus() == StatusColaborador.INATIVO) {
            viavel = false;
            alertas.add("Colaborador inativo: não é permitido alocar este profissional.");
        }
        if (picoProjetado > 100) {
            viavel = false;
            alertas.add("Conflito de capacidade: o pico projetado (" + picoProjetado
                    + "%) excede o limite de 100% no período informado.");
        }
        if (fimPrevisto == null) {
            alertas.add("Alocação sem data fim prevista: compromete capacidade por tempo indeterminado.");
        }
        if (viavel && picoProjetado >= 90) {
            alertas.add("Atenção: o colaborador ficará com alta ocupação (" + picoProjetado + "%).");
        }

        return new AiSimulacaoAlocacaoDTO(
                viavel,
                true,
                false,
                colaborador.getId(),
                colaborador.getNome(),
                empresa.getId(),
                empresa.getNomeFantasia(),
                projeto.strip(),
                funcao.strip(),
                percentualDedicacao,
                inicio,
                fimPrevisto,
                picoAtual,
                picoProjetado,
                capacidadeRestante,
                List.copyOf(alertas),
                mapearAlocacoes(sobrepostas)
        );
    }

    int calcularPicoOcupacao(
            List<AlocacaoEntity> existentes,
            LocalDate inicio,
            LocalDate fimPrevisto,
            int novaDedicacao) {
        LocalDate fimConsulta = fimEfetivo(fimPrevisto);
        List<IntervaloEvento> eventos = new ArrayList<>();

        for (AlocacaoEntity existente : existentes) {
            LocalDate effInicio = existente.getDataInicio().isBefore(inicio) ? inicio : existente.getDataInicio();
            LocalDate fimExistente = fimEfetivo(existente.getDataFimPrevista());
            LocalDate effFim = fimExistente.isAfter(fimConsulta) ? fimConsulta : fimExistente;
            if (!effFim.isBefore(effInicio)) {
                adicionarEventos(eventos, effInicio, effFim, existente.getPercentualDedicacao());
            }
        }
        if (novaDedicacao > 0) {
            adicionarEventos(eventos, inicio, fimConsulta, novaDedicacao);
        }

        eventos.sort(Comparator.comparing(IntervaloEvento::data)
                .thenComparingInt(IntervaloEvento::delta));

        int atual = 0;
        int pico = 0;
        for (IntervaloEvento evento : eventos) {
            atual += evento.delta();
            if (atual > pico) {
                pico = atual;
            }
        }
        return pico;
    }

    private void adicionarEventos(List<IntervaloEvento> eventos, LocalDate inicio, LocalDate fim, int percentual) {
        eventos.add(new IntervaloEvento(inicio, percentual));
        if (fim.isBefore(FIM_ABERTO)) {
            eventos.add(new IntervaloEvento(fim.plusDays(1), -percentual));
        }
    }

    private int buscarOcupacaoAtivaAtual(UUID colaboradorId) {
        List<Object[]> linhas = alocacaoRepository.somarDedicacaoAtivaPorColaboradores(List.of(colaboradorId));
        if (linhas == null || linhas.isEmpty()) {
            return 0;
        }
        return ((Number) linhas.getFirst()[1]).intValue();
    }

    private List<AiConflitoAlocacaoDTO> mapearAlocacoes(List<AlocacaoEntity> alocacoes) {
        return alocacoes.stream()
                .sorted(Comparator.comparing(AlocacaoEntity::getDataInicio))
                .map(a -> new AiConflitoAlocacaoDTO(
                        a.getId(),
                        a.getEmpresa() != null ? a.getEmpresa().getNomeFantasia() : "Não informada",
                        a.getProjeto(),
                        a.getFuncao(),
                        a.getPercentualDedicacao(),
                        a.getDataInicio(),
                        a.getDataFimPrevista(),
                        a.getStatus().name()
                ))
                .toList();
    }

    private ColaboradorEntity buscarColaborador(UUID id) {
        if (id == null) {
            throw new RequisicaoInvalidaException("O colaboradorId é obrigatório.");
        }
        return colaboradorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador não encontrado."));
    }

    private EmpresaEntity buscarEmpresa(UUID id) {
        if (id == null) {
            throw new RequisicaoInvalidaException("O empresaId é obrigatório.");
        }
        return empresaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada."));
    }

    private void validarPercentual(int percentual) {
        if (percentual < 1 || percentual > 100) {
            throw new RequisicaoInvalidaException("O percentual de dedicação deve estar entre 1 e 100.");
        }
    }

    private void validarDatas(LocalDate inicio, LocalDate fim) {
        if (fim != null && fim.isBefore(inicio)) {
            throw new RequisicaoInvalidaException("A data fim prevista não pode ser anterior à data de início.");
        }
    }

    private LocalDate fimEfetivo(LocalDate dataFimPrevista) {
        return dataFimPrevista != null ? dataFimPrevista : FIM_ABERTO;
    }

    private record IntervaloEvento(LocalDate data, int delta) {
    }
}
