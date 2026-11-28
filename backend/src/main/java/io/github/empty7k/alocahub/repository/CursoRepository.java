package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.CursoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CursoRepository extends JpaRepository<CursoEntity, Integer> {
    Optional<CursoEntity> findByIdAndDataExclusaoIsNull(Integer id);

    boolean existsByNomeIgnoreCase(String nome);
}
