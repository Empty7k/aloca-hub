package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.StatusVaga;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.UUID;

public interface VagaRepository extends JpaRepository<VagaEntity, UUID>, JpaSpecificationExecutor<VagaEntity> {

    long countByStatusIn(Collection<StatusVaga> statuses);
}
