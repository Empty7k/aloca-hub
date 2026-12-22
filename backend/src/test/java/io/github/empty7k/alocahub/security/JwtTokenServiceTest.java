package io.github.empty7k.alocahub.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import io.github.empty7k.alocahub.entity.UsuarioEntity;
import io.github.empty7k.alocahub.enums.PerfilUsuario;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenServiceTest {

    @Test
    void deveGerarTokenJwtValidoComClaimsEsperadas() {
        byte[] secretBytes = "test-secret-key-for-jwt-token-service-32bytes!".getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");

        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        JwtTokenService tokenService = new JwtTokenService(encoder, "aloca-hub-test", 3600);
        UUID userId = UUID.randomUUID();
        UsuarioEntity usuario = UsuarioEntity.builder()
                .id(userId)
                .nome("Gestor Teste")
                .email("gestor@alocahub.local")
                .perfil(PerfilUsuario.GESTOR)
                .ativo(true)
                .build();

        String token = tokenService.gerarToken(usuario);
        Jwt decoded = decoder.decode(token);

        assertThat(decoded.getSubject()).isEqualTo(userId.toString());
        assertThat(decoded.getClaimAsString("email")).isEqualTo("gestor@alocahub.local");
        assertThat(decoded.getClaimAsString("nome")).isEqualTo("Gestor Teste");
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("ROLE_GESTOR");
    }
}
