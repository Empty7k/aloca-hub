package io.github.empty7k.alocahub.repository;

import io.github.empty7k.alocahub.entity.ErroImportacaoInstituicaoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ErroImportacaoInstituicaoRepository extends JpaRepository<ErroImportacaoInstituicaoEntity, Integer> {

    Page<ErroImportacaoInstituicaoEntity> findByImportacaoIdOrderByNumeroLinhaAsc(
            Integer importacaoId,
            Pageable pageable
    );
}
