package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.LinguagemEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LinguagemRepository extends JpaRepository<LinguagemEntity, Integer> {

    @Query("""
            SELECT l
            FROM LinguagemEntity l
            ORDER BY LOWER(l.nome) ASC
            """)
    Page<LinguagemEntity> listarAtivos(Pageable pageable);

    @Query("""
            SELECT l
            FROM LinguagemEntity l
            WHERE LOWER(l.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
            ORDER BY LOWER(l.nome) ASC
            """)
    Page<LinguagemEntity> listarAtivosPorNome(@Param("nome") String nome, Pageable pageable);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Integer id);
}
