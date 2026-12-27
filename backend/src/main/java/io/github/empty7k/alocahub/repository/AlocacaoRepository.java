package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.AlocacaoEntity;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AlocacaoRepository
        extends JpaRepository<AlocacaoEntity, UUID>, JpaSpecificationExecutor<AlocacaoEntity> {

    @Query("""
            SELECT a
            FROM AlocacaoEntity a
            WHERE a.colaborador.id = :colaboradorId
              AND a.status IN ('ATIVA', 'PLANEJADA')
              AND a.dataInicio <= :fimEfetivo
              AND (a.dataFimPrevista IS NULL OR a.dataFimPrevista >= :inicio)
            """)
    List<AlocacaoEntity> findConflitantesPorPeriodo(
            @Param("colaboradorId") UUID colaboradorId,
            @Param("inicio") LocalDate inicio,
            @Param("fimEfetivo") LocalDate fimEfetivo);

    @Query("""
            SELECT a
            FROM AlocacaoEntity a
            WHERE a.colaborador.id = :colaboradorId
              AND a.id <> :alocacaoId
              AND a.status IN ('ATIVA', 'PLANEJADA')
              AND a.dataInicio <= :fimEfetivo
              AND (a.dataFimPrevista IS NULL OR a.dataFimPrevista >= :inicio)
            """)
    List<AlocacaoEntity> findConflitantesPorPeriodoExcluindo(
            @Param("colaboradorId") UUID colaboradorId,
            @Param("alocacaoId") UUID alocacaoId,
            @Param("inicio") LocalDate inicio,
            @Param("fimEfetivo") LocalDate fimEfetivo);

    long countByColaboradorIdAndStatus(UUID colaboradorId, StatusAlocacao status);

    long countByStatus(StatusAlocacao status);

    @Query("""
            SELECT a
            FROM AlocacaoEntity a
            WHERE a.status = 'ATIVA'
              AND a.dataFimPrevista IS NOT NULL
              AND a.dataFimPrevista BETWEEN :inicio AND :limite
            ORDER BY a.dataFimPrevista ASC
            """)
    List<AlocacaoEntity> findAlocacoesAtivasVencendoAte(
            @Param("inicio") LocalDate inicio,
            @Param("limite") LocalDate limite);

    @Query("""
            SELECT a.colaborador.id, COALESCE(SUM(a.percentualDedicacao), 0)
            FROM AlocacaoEntity a
            WHERE a.status = io.github.empty7k.alocahub.enums.StatusAlocacao.ATIVA
            GROUP BY a.colaborador.id
            """)
    List<Object[]> somarDedicacaoAtivaPorColaborador();

    @Query("""
            SELECT a.colaborador.id, COALESCE(SUM(a.percentualDedicacao), 0)
            FROM AlocacaoEntity a
            WHERE a.status = io.github.empty7k.alocahub.enums.StatusAlocacao.ATIVA
              AND a.colaborador.id IN :colaboradorIds
            GROUP BY a.colaborador.id
            """)
    List<Object[]> somarDedicacaoAtivaPorColaboradores(@Param("colaboradorIds") Collection<UUID> colaboradorIds);
}
