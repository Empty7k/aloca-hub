package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InstituicaoRepository extends JpaRepository<InstituicaoEntity, Integer> {

    @Query("""
            SELECT i
            FROM InstituicaoEntity i
            ORDER BY LOWER(i.nome) ASC
            """)
    Page<InstituicaoEntity> listarAtivos(Pageable pageable);

    @Query("""
            SELECT i
            FROM InstituicaoEntity i
            WHERE LOWER(i.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
            ORDER BY LOWER(i.nome) ASC
            """)
    Page<InstituicaoEntity> listarAtivosPorNome(@Param("nome") String nome, Pageable pageable);

    boolean existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCase(String nome, String cidade, String uf);

    boolean existsByNomeIgnoreCaseAndCidadeIgnoreCaseAndUfIgnoreCaseAndIdNot(
            String nome, String cidade, String uf, Integer id);
}
