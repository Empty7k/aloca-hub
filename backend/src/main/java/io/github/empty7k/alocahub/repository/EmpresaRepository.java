package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.EmpresaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface EmpresaRepository extends JpaRepository<EmpresaEntity, UUID> {

    @Query("""
            SELECT e
            FROM EmpresaEntity e
            ORDER BY LOWER(e.nomeFantasia) ASC
            """)
    Page<EmpresaEntity> listarAtivos(Pageable pageable);

    @Query("""
            SELECT e
            FROM EmpresaEntity e
            WHERE LOWER(e.nomeFantasia) LIKE LOWER(CONCAT('%', :nome, '%'))
               OR LOWER(e.razaoSocial) LIKE LOWER(CONCAT('%', :nome, '%'))
            ORDER BY LOWER(e.nomeFantasia) ASC
            """)
    Page<EmpresaEntity> listarAtivosPorNome(@Param("nome") String nome, Pageable pageable);

    boolean existsByCnpj(String cnpj);

    boolean existsByCnpjAndIdNot(String cnpj, UUID id);

    long countByAtivaTrue();
}
