package io.github.empty7k.alocahub.entity;

import io.github.empty7k.alocahub.enums.EtapaProcessoSeletivo;
import io.github.empty7k.alocahub.security.SecurityContextAuditor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "candidatura")
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "data_exclusao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CandidaturaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "candidatura_id")
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "vaga_id", nullable = false)
    private VagaEntity vaga;

    @ManyToOne(optional = false)
    @JoinColumn(name = "candidato_id", nullable = false)
    private CandidatoEntity candidato;

    @Enumerated(EnumType.STRING)
    @Column(name = "etapa", nullable = false, length = 25)
    private EtapaProcessoSeletivo etapa;

    @Column(name = "observacoes", columnDefinition = "TEXT")
    private String observacoes;

    @Column(name = "data_candidatura", nullable = false, updatable = false)
    private LocalDateTime dataCandidatura;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    @Column(name = "criado_por", updatable = false)
    private UUID criadoPor;

    @Column(name = "atualizado_por")
    private UUID atualizadoPor;

    @PrePersist
    void prePersist() {
        LocalDateTime agora = LocalDateTime.now();
        if (this.dataCandidatura == null) {
            this.dataCandidatura = agora;
        }
        if (this.criadoEm == null) {
            this.criadoEm = agora;
        }
        this.atualizadoEm = agora;
        if (this.etapa == null) {
            this.etapa = EtapaProcessoSeletivo.TRIAGEM;
        }
        UUID auditor = SecurityContextAuditor.getUsuarioAutenticadoId();
        if (auditor != null) {
            if (this.criadoPor == null) {
                this.criadoPor = auditor;
            }
            this.atualizadoPor = auditor;
        }
    }

    @PreUpdate
    void preUpdate() {
        this.atualizadoEm = LocalDateTime.now();
        UUID auditor = SecurityContextAuditor.getUsuarioAutenticadoId();
        if (auditor != null) {
            this.atualizadoPor = auditor;
        }
    }
}
