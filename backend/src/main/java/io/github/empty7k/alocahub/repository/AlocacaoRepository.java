package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.AlocacaoEntity;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface AlocacaoRepository
        extends JpaRepository<AlocacaoEntity, UUID>, JpaSpecificationExecutor<AlocacaoEntity> {

    @Query("""
            SELECT COALESCE(SUM(a.percentualDedicacao), 0)
            FROM AlocacaoEntity a
            WHERE a.colaborador.id = :colaboradorId
              AND a.status = 'ATIVA'
            """)
    int somarPercentualAtivoPorColaborador(@Param("colaboradorId") UUID colaboradorId);

    @Query("""
            SELECT COALESCE(SUM(a.percentualDedicacao), 0)
            FROM AlocacaoEntity a
            WHERE a.colaborador.id = :colaboradorId
              AND a.status = 'ATIVA'
              AND a.id <> :alocacaoId
            """)
    int somarPercentualAtivoPorColaboradorExcluindo(
            @Param("colaboradorId") UUID colaboradorId,
            @Param("alocacaoId") UUID alocacaoId);

    long countByColaboradorIdAndStatus(UUID colaboradorId, StatusAlocacao status);
}
