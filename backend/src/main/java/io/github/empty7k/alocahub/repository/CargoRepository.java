package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.CargoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CargoRepository extends JpaRepository<CargoEntity, Integer> {
    
    @Query("""
        SELECT c
        FROM CargoEntity c
        ORDER BY LOWER(c.nome) ASC
    """)
    Page<CargoEntity> listarAtivos(Pageable pageable);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Integer id);

    boolean existsByNomeIgnoreCase(String nome);
}