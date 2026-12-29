package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.RefreshTokenEntity;
import io.github.empty7k.alocahub.entity.UsuarioEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.PerfilUsuario;
import io.github.empty7k.alocahub.exception.AutenticacaoException;
import io.github.empty7k.alocahub.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Test
    void deveEmitirTokenArmazenandoApenasHashSha256() {
        RefreshTokenService service = new RefreshTokenService(refreshTokenRepository, 3600);
        UsuarioEntity usuario = UsuarioEntity.builder()
                .id(UUID.randomUUID()).perfil(PerfilUsuario.ADMIN).ativo(true).build();

        when(refreshTokenRepository.save(any(RefreshTokenEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        String rawToken = service.emitir(usuario);

        ArgumentCaptor<RefreshTokenEntity> captor = ArgumentCaptor.forClass(RefreshTokenEntity.class);
        verify(refreshTokenRepository).save(captor.capture());

        RefreshTokenEntity salvo = captor.getValue();
        assertThat(salvo.getTokenHash()).hasSize(64).isNotEqualTo(rawToken);
        assertThat(salvo.getTokenHash()).isEqualTo(RefreshTokenService.calcularHash(rawToken));
        assertThat(salvo.isRevogado()).isFalse();
    }

    @Test
    void deveRotacionarTokenValido() {
        RefreshTokenService service = new RefreshTokenService(refreshTokenRepository, 3600);
        UsuarioEntity usuario = UsuarioEntity.builder()
                .id(UUID.randomUUID()).perfil(PerfilUsuario.GESTOR).ativo(true).build();
        RefreshTokenEntity entity = RefreshTokenEntity.builder()
                .id(UUID.randomUUID()).usuario(usuario)
                .tokenHash(RefreshTokenService.calcularHash("token-ok"))
                .expiraEm(LocalDateTime.now().plusHours(1))
                .revogado(false)
                .build();

        when(refreshTokenRepository.findByTokenHash(entity.getTokenHash())).thenReturn(Optional.of(entity));

        UsuarioEntity resultado = service.validarERotacionar("token-ok");

        assertThat(resultado.getId()).isEqualTo(usuario.getId());
        assertThat(entity.isRevogado()).isTrue();
        assertThat(entity.getRevogadoEm()).isNotNull();
        verify(refreshTokenRepository).save(entity);
    }

    @Test
    void deveDetectarReusoERevogarTodosOsTokensDoUsuario() {
        AuditoriaService auditoriaService = mock(AuditoriaService.class);
        RefreshTokenService service = new RefreshTokenService(refreshTokenRepository, 3600, auditoriaService);
        UUID userId = UUID.randomUUID();
        UsuarioEntity usuario = UsuarioEntity.builder().id(userId).ativo(true).build();
        RefreshTokenEntity revogado = RefreshTokenEntity.builder()
                .id(UUID.randomUUID()).usuario(usuario)
                .tokenHash(RefreshTokenService.calcularHash("token-usado"))
                .expiraEm(LocalDateTime.now().plusHours(1))
                .revogado(true)
                .build();

        when(refreshTokenRepository.findByTokenHash(revogado.getTokenHash())).thenReturn(Optional.of(revogado));

        assertThatThrownBy(() -> service.validarERotacionar("token-usado"))
                .isInstanceOf(AutenticacaoException.class);
        verify(refreshTokenRepository).revogarTodosAtivosPorUsuario(eq(userId), any(LocalDateTime.class));
        verify(auditoriaService).registrarComUsuario(
                eq(userId),
                eq(AcaoAuditoria.REUSO_REFRESH_TOKEN),
                eq("AUTH"),
                eq(userId.toString()),
                anyString());
    }

    @Test
    void deveRejeitarTokenExpiradoERevogarNoLogout() {
        RefreshTokenService service = new RefreshTokenService(refreshTokenRepository, 3600);
        UUID userId = UUID.randomUUID();
        UsuarioEntity usuario = UsuarioEntity.builder().id(userId).ativo(true).build();
        RefreshTokenEntity expirado = RefreshTokenEntity.builder()
                .id(UUID.randomUUID()).usuario(usuario)
                .tokenHash(RefreshTokenService.calcularHash("token-exp"))
                .expiraEm(LocalDateTime.now().minusMinutes(5))
                .revogado(false)
                .build();

        when(refreshTokenRepository.findByTokenHash(expirado.getTokenHash())).thenReturn(Optional.of(expirado));

        assertThatThrownBy(() -> service.validarERotacionar("token-exp"))
                .isInstanceOf(AutenticacaoException.class);
        assertThat(expirado.isRevogado()).isTrue();

        RefreshTokenEntity ativo = RefreshTokenEntity.builder()
                .id(UUID.randomUUID()).usuario(usuario)
                .tokenHash(RefreshTokenService.calcularHash("token-logout"))
                .expiraEm(LocalDateTime.now().plusHours(1))
                .revogado(false)
                .build();
        when(refreshTokenRepository.findByTokenHash(ativo.getTokenHash())).thenReturn(Optional.of(ativo));

        assertThat(service.revogar("token-logout")).isEqualTo(userId);
        assertThat(ativo.isRevogado()).isTrue();
    }
}
