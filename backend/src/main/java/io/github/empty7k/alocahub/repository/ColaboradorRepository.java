package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ColaboradorRepository
        extends JpaRepository<ColaboradorEntity, UUID>, JpaSpecificationExecutor<ColaboradorEntity> {

    @Query("SELECT c FROM ColaboradorEntity c ORDER BY LOWER(c.nome) ASC")
    Page<ColaboradorEntity> listarAtivos(Pageable pageable);

    @Query("""
            SELECT c FROM ColaboradorEntity c
            WHERE LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
            ORDER BY LOWER(c.nome) ASC
            """)
    Page<ColaboradorEntity> listarAtivosPorNome(@Param("nome") String nome, Pageable pageable);

    @Query("SELECT c FROM ColaboradorEntity c WHERE c.status = :status ORDER BY LOWER(c.nome) ASC")
    Page<ColaboradorEntity> listarAtivosPorStatus(@Param("status") StatusColaborador status, Pageable pageable);

    @Query("""
            SELECT c FROM ColaboradorEntity c
            WHERE LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
              AND c.status = :status
            ORDER BY LOWER(c.nome) ASC
            """)
    Page<ColaboradorEntity> listarAtivosPorNomeEStatus(
            @Param("nome") String nome,
            @Param("status") StatusColaborador status,
            Pageable pageable);

    boolean existsByEmailCorporativoIgnoreCase(String emailCorporativo);

    boolean existsByEmailCorporativoIgnoreCaseAndIdNot(String emailCorporativo, UUID id);

    List<ColaboradorEntity> findByStatus(StatusColaborador status);

    long countByStatusNot(StatusColaborador status);

    long countByStatus(StatusColaborador status);

    @Query("SELECT c.senioridade, COUNT(c) FROM ColaboradorEntity c WHERE c.status <> 'INATIVO' GROUP BY c.senioridade")
    List<Object[]> contarAtivosPorSenioridade();
}
