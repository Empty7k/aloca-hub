package io.github.empty7k.alocahub.entity;

import io.github.empty7k.alocahub.enums.StatusImportacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "importacao_instituicao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImportacaoInstituicaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "importacao_id")
    private Integer id;

    @Column(name = "nome_arquivo", nullable = false, length = 255)
    private String nomeArquivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusImportacao status;

    @Column(name = "data_recebimento", nullable = false)
    private LocalDateTime dataRecebimento;

    @Column(name = "data_inicio")
    private LocalDateTime dataInicio;

    @Column(name = "data_fim")
    private LocalDateTime dataFim;

    @Column(name = "total_linhas", nullable = false)
    private Integer totalLinhas;

    @Column(name = "total_sucesso", nullable = false)
    private Integer totalSucesso;

    @Column(name = "total_erros", nullable = false)
    private Integer totalErros;
}
