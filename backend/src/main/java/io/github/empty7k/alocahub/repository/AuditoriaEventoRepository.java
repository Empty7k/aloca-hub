package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.AuditoriaEventoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface AuditoriaEventoRepository
        extends JpaRepository<AuditoriaEventoEntity, UUID>, JpaSpecificationExecutor<AuditoriaEventoEntity> {
}
