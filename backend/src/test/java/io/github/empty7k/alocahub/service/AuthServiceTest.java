package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.auth.CriarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.LoginRequestDTO;
import io.github.empty7k.alocahub.dto.auth.TokenResponseDTO;
import io.github.empty7k.alocahub.dto.auth.UsuarioResponseDTO;
import io.github.empty7k.alocahub.entity.UsuarioEntity;
import io.github.empty7k.alocahub.enums.PerfilUsuario;
import io.github.empty7k.alocahub.exception.AutenticacaoException;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.repository.UsuarioRepository;
import io.github.empty7k.alocahub.security.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenService jwtTokenService;

    @InjectMocks
    private AuthService authService;

    @Test
    void deveAutenticarUsuarioAtivoComCredenciaisValidas() {
        UUID id = UUID.randomUUID();
        UsuarioEntity usuario = UsuarioEntity.builder()
                .id(id).nome("Admin").email("admin@alocahub.local")
                .senhaHash("hash").perfil(PerfilUsuario.ADMIN).ativo(true).build();

        when(usuarioRepository.findByEmailIgnoreCase("admin@alocahub.local")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("SenhaForte123", "hash")).thenReturn(true);
        when(jwtTokenService.gerarToken(usuario)).thenReturn("jwt-token");
        when(jwtTokenService.getExpirationSeconds()).thenReturn(3600L);

        TokenResponseDTO response = authService.autenticar(new LoginRequestDTO(" Admin@AlocaHub.local ", "SenhaForte123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.usuario().id()).isEqualTo(id);
    }

    @Test
    void deveRetornarMensagemGenericaParaEmailInexistenteSenhaErradaOuInativo() {
        when(usuarioRepository.findByEmailIgnoreCase("naoexiste@alocahub.local")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> authService.autenticar(new LoginRequestDTO("naoexiste@alocahub.local", "12345678")))
                .isInstanceOf(AutenticacaoException.class)
                .hasMessage("Credenciais inválidas.");

        UsuarioEntity ativo = UsuarioEntity.builder()
                .id(UUID.randomUUID()).email("a@b.com").senhaHash("hash").perfil(PerfilUsuario.RECRUTADOR).ativo(true).build();
        when(usuarioRepository.findByEmailIgnoreCase("a@b.com")).thenReturn(Optional.of(ativo));
        when(passwordEncoder.matches("errada", "hash")).thenReturn(false);
        assertThatThrownBy(() -> authService.autenticar(new LoginRequestDTO("a@b.com", "errada")))
                .isInstanceOf(AutenticacaoException.class)
                .hasMessage("Credenciais inválidas.");

        UsuarioEntity inativo = UsuarioEntity.builder()
                .id(UUID.randomUUID()).email("inativo@b.com").senhaHash("hash").perfil(PerfilUsuario.RECRUTADOR).ativo(false).build();
        when(usuarioRepository.findByEmailIgnoreCase("inativo@b.com")).thenReturn(Optional.of(inativo));
        assertThatThrownBy(() -> authService.autenticar(new LoginRequestDTO("inativo@b.com", "qualquer")))
                .isInstanceOf(AutenticacaoException.class)
                .hasMessage("Credenciais inválidas.");
    }

    @Test
    void deveCriarUsuarioComHashBCryptEBloquearEmailDuplicado() {
        CriarUsuarioRequestDTO request = new CriarUsuarioRequestDTO(
                "  Maria  ", " Maria@AlocaHub.local ", "SenhaForte123", PerfilUsuario.RECRUTADOR);

        when(usuarioRepository.existsByEmailIgnoreCase("maria@alocahub.local")).thenReturn(false);
        when(passwordEncoder.encode("SenhaForte123")).thenReturn("$2a$10$hash");
        when(usuarioRepository.save(any(UsuarioEntity.class))).thenAnswer(inv -> {
            UsuarioEntity entity = inv.getArgument(0);
            entity.setId(UUID.randomUUID());
            return entity;
        });

        UsuarioResponseDTO criado = authService.criarUsuario(request);

        assertThat(criado.nome()).isEqualTo("Maria");
        assertThat(criado.email()).isEqualTo("maria@alocahub.local");
        assertThat(criado.perfil()).isEqualTo(PerfilUsuario.RECRUTADOR);
        assertThat(criado.ativo()).isTrue();

        when(usuarioRepository.existsByEmailIgnoreCase("maria@alocahub.local")).thenReturn(true);
        assertThatThrownBy(() -> authService.criarUsuario(request))
                .isInstanceOf(RecursoJaExisteException.class);
    }
}
