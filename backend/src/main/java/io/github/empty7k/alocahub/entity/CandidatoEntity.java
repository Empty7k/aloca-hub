package io.github.empty7k.alocahub.entity;

import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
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

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "candidato")
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "data_exclusao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CandidatoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "candidato_id")
    private UUID id;

    @Column(name = "nome", nullable = false, length = 120)
    private String nome;

    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "telefone", length = 20)
    private String telefone;

    @Column(name = "linkedin_url", length = 255)
    private String linkedinUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "senioridade", nullable = false, length = 20)
    private Senioridade senioridade;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private StatusCandidato status;

    @ManyToOne
    @JoinColumn(name = "trilha_id")
    private TrilhaEntity trilha;

    @ManyToOne
    @JoinColumn(name = "graduacao_curso_id")
    private CursoEntity curso;

    @ManyToOne
    @JoinColumn(name = "graduacao_instituicao_id")
    private InstituicaoEntity instituicao;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "candidato_linguagem",
            joinColumns = @JoinColumn(name = "candidato_id"),
            inverseJoinColumns = @JoinColumn(name = "linguagem_programacao_id")
    )
    @Builder.Default
    private Set<LinguagemEntity> linguagens = new HashSet<>();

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
            this.status = StatusCandidato.EM_ANALISE;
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
