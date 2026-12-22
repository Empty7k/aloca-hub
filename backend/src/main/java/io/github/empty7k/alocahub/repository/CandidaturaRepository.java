package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.CandidaturaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface CandidaturaRepository
        extends JpaRepository<CandidaturaEntity, UUID>, JpaSpecificationExecutor<CandidaturaEntity> {

    boolean existsByVagaIdAndCandidatoId(UUID vagaId, UUID candidatoId);
}
