package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.InstituicaoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InstituicaoRepository extends JpaRepository<InstituicaoEntity, Integer> {
    Optional<InstituicaoEntity> findByIdAndDataExclusaoIsNull(Integer id);
}
