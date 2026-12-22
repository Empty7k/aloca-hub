package io.github.empty7k.alocahub.entity;

import io.github.empty7k.alocahub.enums.StatusAlocacao;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "alocacao")
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "data_exclusao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlocacaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "alocacao_id")
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "colaborador_id", nullable = false)
    private ColaboradorEntity colaborador;

    @ManyToOne(optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private EmpresaEntity empresa;

    @Column(name = "projeto", nullable = false, length = 120)
    private String projeto;

    @Column(name = "funcao", nullable = false, length = 80)
    private String funcao;

    @Column(name = "percentual_dedicacao", nullable = false)
    private Integer percentualDedicacao;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim_prevista")
    private LocalDate dataFimPrevista;

    @Column(name = "data_fim_real")
    private LocalDate dataFimReal;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusAlocacao status;

    @Column(name = "observacoes", columnDefinition = "TEXT")
    private String observacoes;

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
        if (this.criadoEm == null) {
            this.criadoEm = agora;
        }
        this.atualizadoEm = agora;
        if (this.status == null) {
            this.status = StatusAlocacao.ATIVA;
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
