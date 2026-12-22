package io.github.empty7k.alocahub.dto.empresa;

import java.util.UUID;

public record EmpresaResponseDTO(
        UUID id,
        String razaoSocial,
        String nomeFantasia,
        String cnpj,
        String emailContato,
        String telefone,
        String cidade,
        String uf,
        boolean ativa
) {
}
