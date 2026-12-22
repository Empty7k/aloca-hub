package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.TrilhaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TrilhaRepository extends JpaRepository<TrilhaEntity, Integer> {

    @Query("""
            SELECT t
            FROM TrilhaEntity t
            ORDER BY LOWER(t.nome) ASC
            """)
    Page<TrilhaEntity> listarAtivos(Pageable pageable);

    @Query("""
            SELECT t
            FROM TrilhaEntity t
            WHERE LOWER(t.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
            ORDER BY LOWER(t.nome) ASC
            """)
    Page<TrilhaEntity> listarAtivosPorNome(@Param("nome") String nome, Pageable pageable);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Integer id);
}
