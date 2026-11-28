package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.LinguagemEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LinguagemRepository extends JpaRepository<LinguagemEntity, Integer> {

    /*
     * Consulta JPQL (Java Persistence Query Language) que retorna apenas as
     * linguagens ativas, ordenadas alfabeticamente pelo nome, ignorando
     * diferenças entre letras maiúsculas e minúsculas por meio da função LOWER().
     *
     * Por trabalhar com entidades e atributos Java, o JPQL é independente do
     * banco de dados utilizado. O Hibernate traduz a consulta para o SQL
     * correspondente ao dialeto do banco configurado, permitindo utilizar
     * diferentes bancos de dados sem precisar reescrever a consulta.
     *
     * O Pageable permite aplicar a paginação dos resultados, enquanto o Spring
     * Data JPA gera a consulta de contagem para obter o total de registros e páginas.
     */
    @Query("""
                SELECT l
                FROM LinguagemEntity l
                ORDER BY LOWER(l.nome) ASC
            """)
    Page<LinguagemEntity> listarAtivas(Pageable pageable);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Integer id);

    boolean existsByNomeIgnoreCase(String nome);
}
