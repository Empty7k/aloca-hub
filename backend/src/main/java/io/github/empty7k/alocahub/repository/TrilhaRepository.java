package io.github.empty7k.alocahub.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.empty7k.alocahub.entity.TrilhaEntity;

public interface TrilhaRepository extends JpaRepository<TrilhaEntity, Integer> {
    Optional<TrilhaEntity> findByIdAndDataExclusaoIsNull(Integer id);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Integer id);

    boolean existsByNomeIgnoreCase(String nome);
}
