package io.github.empty7k.alocahub.entity;

import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.security.SecurityContextAuditor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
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
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "vaga")
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "data_exclusao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VagaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "vaga_id")
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private EmpresaEntity empresa;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cargo_id", nullable = false)
    private CargoEntity cargo;

    @ManyToOne
    @JoinColumn(name = "trilha_id")
    private TrilhaEntity trilha;

    @Column(name = "titulo", nullable = false, length = 120)
    private String titulo;

    @Column(name = "descricao", columnDefinition = "TEXT")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(name = "senioridade", nullable = false, length = 20)
    private Senioridade senioridade;

    @Column(name = "quantidade_posicoes", nullable = false)
    private Integer quantidadePosicoes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusVaga status;

    @Column(name = "data_abertura", nullable = false)
    private LocalDate dataAbertura;

    @Column(name = "data_fechamento")
    private LocalDate dataFechamento;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "vaga_linguagem",
            joinColumns = @JoinColumn(name = "vaga_id"),
            inverseJoinColumns = @JoinColumn(name = "linguagem_programacao_id")
    )
    @Builder.Default
    private Set<LinguagemEntity> linguagens = new HashSet<>();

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
            this.status = StatusVaga.ABERTA;
        }
        if (this.dataAbertura == null) {
            this.dataAbertura = LocalDate.now();
        }
        if (this.quantidadePosicoes == null) {
            this.quantidadePosicoes = 1;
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
