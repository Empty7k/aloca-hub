package io.github.empty7k.alocahub.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "trilha_desenvolvimento")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TrilhaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "trilha_id")
    private Integer id;

    @Column(name = "nome", nullable = false, unique = true, length = 20)
    private String nome;

    @Column(name = "descricao", nullable = false, length = 50)
    private String descricao;

    @Column(name = "data_exclusao")
    private LocalDateTime dataExclusao;
}
