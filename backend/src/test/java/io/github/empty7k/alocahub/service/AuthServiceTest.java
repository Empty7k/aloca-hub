package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.auth.AlterarSenhaRequestDTO;
import io.github.empty7k.alocahub.dto.auth.AtualizarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.CriarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.LoginRequestDTO;
import io.github.empty7k.alocahub.dto.auth.RefreshTokenRequestDTO;
import io.github.empty7k.alocahub.dto.auth.TokenResponseDTO;
import io.github.empty7k.alocahub.dto.auth.UsuarioResponseDTO;
import io.github.empty7k.alocahub.entity.UsuarioEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.PerfilUsuario;
import io.github.empty7k.alocahub.exception.AutenticacaoException;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenService jwtTokenService;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private AuthService authService;

    @Test
    void deveAutenticarERetornarAccessERefreshToken() {
        UUID id = UUID.randomUUID();
        UsuarioEntity usuario = UsuarioEntity.builder()
                .id(id).nome("Admin").email("admin@alocahub.local")
                .senhaHash("hash").perfil(PerfilUsuario.ADMIN).ativo(true).build();

        when(usuarioRepository.findByEmailIgnoreCase("admin@alocahub.local")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("SenhaForte123", "hash")).thenReturn(true);
        when(jwtTokenService.gerarToken(usuario)).thenReturn("jwt-token");
        when(jwtTokenService.getExpirationSeconds()).thenReturn(3600L);
        when(refreshTokenService.emitir(usuario)).thenReturn("refresh-token");

        TokenResponseDTO response = authService.autenticar(new LoginRequestDTO(" Admin@AlocaHub.local ", "SenhaForte123"));

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.usuario().id()).isEqualTo(id);
        verify(auditoriaService).registrarComUsuario(eq(id), eq(AcaoAuditoria.LOGIN_SUCESSO), eq("AUTH"), any(), any());
    }

    @Test
    void deveRetornarMensagemGenericaERegistrarFalhaNoLogin() {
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
    }

    @Test
    void deveRenovarTokenEFazerLogout() {
        UUID id = UUID.randomUUID();
        UsuarioEntity usuario = UsuarioEntity.builder()
                .id(id).nome("Gestor").email("gestor@b.com").perfil(PerfilUsuario.GESTOR).ativo(true).build();
        when(refreshTokenService.validarERotacionar("old-rt")).thenReturn(usuario);
        when(jwtTokenService.gerarToken(usuario)).thenReturn("new-jwt");
        when(jwtTokenService.getExpirationSeconds()).thenReturn(3600L);
        when(refreshTokenService.emitir(usuario)).thenReturn("new-rt");

        TokenResponseDTO renewed = authService.renovarToken(new RefreshTokenRequestDTO("old-rt"));
        assertThat(renewed.accessToken()).isEqualTo("new-jwt");
        assertThat(renewed.refreshToken()).isEqualTo("new-rt");

        when(refreshTokenService.revogar("new-rt")).thenReturn(id);
        authService.logout(new RefreshTokenRequestDTO("new-rt"));
        verify(auditoriaService).registrarComUsuario(eq(id), eq(AcaoAuditoria.LOGOUT), eq("AUTH"), any(), any());
    }

    @Test
    void deveAlterarSenhaERevogarSessoes() {
        UUID id = UUID.randomUUID();
        UsuarioEntity usuario = UsuarioEntity.builder().id(id).senhaHash("old-hash").ativo(true).build();
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("Atual123!", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("Nova1234!", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("Nova1234!")).thenReturn("new-hash");

        authService.alterarSenha(id, new AlterarSenhaRequestDTO("Atual123!", "Nova1234!"));

        assertThat(usuario.getSenhaHash()).isEqualTo("new-hash");
        verify(refreshTokenService).revogarTodosDoUsuario(id);

        assertThatThrownBy(() -> authService.alterarSenha(id, new AlterarSenhaRequestDTO("errada", "Nova1234!")))
                .isInstanceOf(RequisicaoInvalidaException.class);
    }

    @Test
    void deveGerenciarUsuariosEBloquearAutoExclusaoEDesativacao() {
        UUID adminId = UUID.randomUUID();
        UUID outroId = UUID.randomUUID();
        UsuarioEntity admin = UsuarioEntity.builder()
                .id(adminId).nome("Admin").email("admin@b.com").perfil(PerfilUsuario.ADMIN).ativo(true).build();
        when(usuarioRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(usuarioRepository.existsByEmailIgnoreCaseAndIdNot("admin@b.com", adminId)).thenReturn(false);

        assertThatThrownBy(() -> authService.atualizarUsuario(
                adminId, new AtualizarUsuarioRequestDTO("Admin", "admin@b.com", PerfilUsuario.ADMIN, false), adminId))
                .isInstanceOf(RequisicaoInvalidaException.class);

        assertThatThrownBy(() -> authService.excluirUsuario(adminId, adminId))
                .isInstanceOf(RequisicaoInvalidaException.class);

        UsuarioEntity outro = UsuarioEntity.builder()
                .id(outroId).nome("Outro").email("outro@b.com").perfil(PerfilUsuario.RECRUTADOR).ativo(true).build();
        when(usuarioRepository.findById(outroId)).thenReturn(Optional.of(outro));
        authService.excluirUsuario(outroId, adminId);
        verify(refreshTokenService).revogarTodosDoUsuario(outroId);
        verify(usuarioRepository).delete(outro);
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
        assertThat(criado.email()).isEqualTo("maria@alocahub.local");

        when(usuarioRepository.existsByEmailIgnoreCase("maria@alocahub.local")).thenReturn(true);
        assertThatThrownBy(() -> authService.criarUsuario(request))
                .isInstanceOf(RecursoJaExisteException.class);
    }
}
