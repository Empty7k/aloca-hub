package io.github.empty7k.alocahub.dto.auth;

public record TokenResponseDTO(
        String accessToken,
        String tokenType,
        long expiresIn,
        UsuarioResponseDTO usuario
) {
}
