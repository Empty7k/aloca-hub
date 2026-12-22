package io.github.empty7k.alocahub.dto.auth;

import io.github.empty7k.alocahub.enums.PerfilUsuario;

import java.util.UUID;

public record UsuarioResponseDTO(
        UUID id,
        String nome,
        String email,
        PerfilUsuario perfil,
        boolean ativo
) {
}
