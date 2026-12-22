package io.github.empty7k.alocahub.mapper;

import io.github.empty7k.alocahub.dto.empresa.EmpresaResponseDTO;
import io.github.empty7k.alocahub.entity.EmpresaEntity;

public final class EmpresaMapper {

    private EmpresaMapper() {
    }

    public static EmpresaResponseDTO toResponseDTO(EmpresaEntity empresa) {
        return new EmpresaResponseDTO(
                empresa.getId(),
                empresa.getRazaoSocial(),
                empresa.getNomeFantasia(),
                empresa.getCnpj(),
                empresa.getEmailContato(),
                empresa.getTelefone(),
                empresa.getCidade(),
                empresa.getUf(),
                empresa.isAtiva()
        );
    }
}
