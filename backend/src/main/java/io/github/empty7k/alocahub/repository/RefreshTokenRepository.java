package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, UUID> {

    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
            UPDATE RefreshTokenEntity r
            SET r.revogado = true, r.revogadoEm = :agora
            WHERE r.usuario.id = :usuarioId
              AND r.revogado = false
            """)
    int revogarTodosAtivosPorUsuario(
            @Param("usuarioId") UUID usuarioId,
            @Param("agora") LocalDateTime agora);
}
