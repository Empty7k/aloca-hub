package io.github.empty7k.alocahub.entity;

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
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

@Entity
@Table(name = "linguagem_programacao")
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "data_exclusao")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LinguagemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "linguagem_programacao_id")
    private Integer id;

    @Column(name = "nome", nullable = false, unique = true, length = 30)
    private String nome;
}
