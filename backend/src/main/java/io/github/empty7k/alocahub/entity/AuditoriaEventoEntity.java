package io.github.empty7k.alocahub.entity;

import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "auditoria_evento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditoriaEventoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "auditoria_id")
    private UUID id;

    @Column(name = "usuario_id")
    private UUID usuarioId;

    @Enumerated(EnumType.STRING)
    @Column(name = "acao", nullable = false, length = 30)
    private AcaoAuditoria acao;

    @Column(name = "recurso", nullable = false, length = 40)
    private String recurso;

    @Column(name = "recurso_id", length = 64)
    private String recursoId;

    @Column(name = "detalhe", length = 255)
    private String detalhe;

    @Column(name = "ip_origem", length = 45)
    private String ipOrigem;

    @Column(name = "data_evento", nullable = false, updatable = false)
    private LocalDateTime dataEvento;

    @PrePersist
    void prePersist() {
        if (this.dataEvento == null) {
            this.dataEvento = LocalDateTime.now();
        }
    }
}
