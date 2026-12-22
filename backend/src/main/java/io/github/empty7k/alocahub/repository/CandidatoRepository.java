package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CandidatoRepository extends JpaRepository<CandidatoEntity, UUID> {

    @Query("SELECT c FROM CandidatoEntity c ORDER BY LOWER(c.nome) ASC")
    Page<CandidatoEntity> listarAtivos(Pageable pageable);

    @Query("""
            SELECT c FROM CandidatoEntity c
            WHERE LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
            ORDER BY LOWER(c.nome) ASC
            """)
    Page<CandidatoEntity> listarAtivosPorNome(@Param("nome") String nome, Pageable pageable);

    @Query("SELECT c FROM CandidatoEntity c WHERE c.status = :status ORDER BY LOWER(c.nome) ASC")
    Page<CandidatoEntity> listarAtivosPorStatus(@Param("status") StatusCandidato status, Pageable pageable);

    @Query("""
            SELECT c FROM CandidatoEntity c
            WHERE LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
              AND c.status = :status
            ORDER BY LOWER(c.nome) ASC
            """)
    Page<CandidatoEntity> listarAtivosPorNomeEStatus(
            @Param("nome") String nome,
            @Param("status") StatusCandidato status,
            Pageable pageable);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    List<CandidatoEntity> findByStatusNotIn(Collection<StatusCandidato> statuses);

    @Query("SELECT c.status, COUNT(c) FROM CandidatoEntity c GROUP BY c.status")
    List<Object[]> contarPorStatus();
}
