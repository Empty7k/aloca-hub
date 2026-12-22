package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.CursoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CursoRepository extends JpaRepository<CursoEntity, Integer> {

    @Query("""
            SELECT c
            FROM CursoEntity c
            ORDER BY LOWER(c.nome) ASC
            """)
    Page<CursoEntity> listarAtivos(Pageable pageable);

    @Query("""
            SELECT c
            FROM CursoEntity c
            WHERE LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
            ORDER BY LOWER(c.nome) ASC
            """)
    Page<CursoEntity> listarAtivosPorNome(@Param("nome") String nome, Pageable pageable);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Integer id);
}
