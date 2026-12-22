package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.CargoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CargoRepository extends JpaRepository<CargoEntity, Integer> {

    @Query("""
            SELECT c
            FROM CargoEntity c
            ORDER BY LOWER(c.nome) ASC
            """)
    Page<CargoEntity> listarAtivos(Pageable pageable);

    @Query("""
            SELECT c
            FROM CargoEntity c
            WHERE LOWER(c.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
            ORDER BY LOWER(c.nome) ASC
            """)
    Page<CargoEntity> listarAtivosPorNome(@Param("nome") String nome, Pageable pageable);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Integer id);
}
