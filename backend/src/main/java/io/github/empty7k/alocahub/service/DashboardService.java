package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.dashboard.AlocacaoVencendoDTO;
import io.github.empty7k.alocahub.dto.dashboard.DashboardResumoResponseDTO;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.EmpresaRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final EmpresaRepository empresaRepository;
    private final CandidatoRepository candidatoRepository;
    private final ColaboradorRepository colaboradorRepository;
    private final VagaRepository vagaRepository;
    private final AlocacaoRepository alocacaoRepository;

    public DashboardResumoResponseDTO obterResumo(int diasAviso) {
        long empresasAtivas = empresaRepository.countByAtivaTrue();
        long candidatosAtivos = candidatoRepository.count();
        long colaboradoresAtivos = colaboradorRepository.countByStatusNot(StatusColaborador.INATIVO);
        long colaboradoresDisponiveis = colaboradorRepository.countByStatus(StatusColaborador.DISPONIVEL);
        long colaboradoresAlocados = colaboradorRepository.countByStatus(StatusColaborador.ALOCADO);

        double taxaOcupacao = colaboradoresAtivos == 0
                ? 0.0
                : BigDecimal.valueOf(colaboradoresAlocados * 100.0 / colaboradoresAtivos)
                        .setScale(2, RoundingMode.HALF_UP)
                        .doubleValue();

        long vagasAbertas = vagaRepository.countByStatusIn(List.of(StatusVaga.ABERTA, StatusVaga.EM_ANDAMENTO));
        long alocacoesAtivas = alocacaoRepository.countByStatus(StatusAlocacao.ATIVA);
        long alocacoesPlanejadas = alocacaoRepository.countByStatus(StatusAlocacao.PLANEJADA);

        Map<String, Long> porSenioridade = mapearContagens(colaboradorRepository.contarAtivosPorSenioridade());
        Map<String, Long> porStatus = mapearContagens(candidatoRepository.contarPorStatus());

        long parcialmenteAlocados = 0L;
        long totalmenteAlocados = 0L;
        for (Object[] linha : alocacaoRepository.somarDedicacaoAtivaPorColaborador()) {
            long soma = ((Number) linha[1]).longValue();
            if (soma >= 100L) {
                totalmenteAlocados++;
            } else if (soma > 0L) {
                parcialmenteAlocados++;
            }
        }

        LocalDate hoje = LocalDate.now();
        List<AlocacaoVencendoDTO> vencendo = alocacaoRepository
                .findAlocacoesAtivasVencendoAte(hoje, hoje.plusDays(diasAviso))
                .stream()
                .map(a -> new AlocacaoVencendoDTO(
                        a.getId(),
                        a.getColaborador().getId(),
                        a.getColaborador().getNome(),
                        a.getEmpresa().getId(),
                        a.getEmpresa().getNomeFantasia(),
                        a.getProjeto(),
                        a.getDataFimPrevista()
                ))
                .toList();

        return new DashboardResumoResponseDTO(
                empresasAtivas,
                candidatosAtivos,
                colaboradoresAtivos,
                colaboradoresDisponiveis,
                colaboradoresAlocados,
                taxaOcupacao,
                vagasAbertas,
                alocacoesAtivas,
                alocacoesPlanejadas,
                porSenioridade,
                porStatus,
                vencendo,
                parcialmenteAlocados,
                totalmenteAlocados
        );
    }

    private Map<String, Long> mapearContagens(List<Object[]> linhas) {
        Map<String, Long> mapa = new LinkedHashMap<>();
        for (Object[] linha : linhas) {
            mapa.put(String.valueOf(linha[0]), ((Number) linha[1]).longValue());
        }
        return mapa;
    }
}
