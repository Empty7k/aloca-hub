package io.github.empty7k.alocahub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "erro_importacao_instituicao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ErroImportacaoInstituicaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "erro_importacao_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "importacao_id", nullable = false)
    private ImportacaoInstituicaoEntity importacao;

    @Column(name = "numero_linha", nullable = false)
    private Integer numeroLinha;

    @Column(name = "descricao", nullable = false, columnDefinition = "TEXT")
    private String descricao;
}
