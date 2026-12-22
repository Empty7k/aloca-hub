package io.github.empty7k.alocahub.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequestDTO(
        @NotBlank(message = "O refresh token é obrigatório")
        String refreshToken
) {
}
