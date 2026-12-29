package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.entity.RefreshTokenEntity;
import io.github.empty7k.alocahub.entity.UsuarioEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.exception.AutenticacaoException;
import io.github.empty7k.alocahub.repository.RefreshTokenRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class RefreshTokenService {

    private static final String MENSAGEM_INVALIDO = "Refresh token inválido ou expirado.";
    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshExpirationSeconds;
    private final AuditoriaService auditoriaService;
    private final SecureRandom secureRandom = new SecureRandom();

    RefreshTokenService(RefreshTokenRepository refreshTokenRepository, long refreshExpirationSeconds) {
        this(refreshTokenRepository, refreshExpirationSeconds, (AuditoriaService) null);
    }

    RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            long refreshExpirationSeconds,
            AuditoriaService auditoriaService) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpirationSeconds = refreshExpirationSeconds;
        this.auditoriaService = auditoriaService;
    }

    @Autowired
    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${security.jwt.refresh-expiration-seconds:604800}") long refreshExpirationSeconds,
            ObjectProvider<AuditoriaService> auditoriaServiceProvider) {
        this(refreshTokenRepository, refreshExpirationSeconds, auditoriaServiceProvider.getIfAvailable());
    }

    public String emitir(UsuarioEntity usuario) {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        LocalDateTime agora = LocalDateTime.now();

        RefreshTokenEntity entity = RefreshTokenEntity.builder()
                .usuario(usuario)
                .tokenHash(calcularHash(rawToken))
                .expiraEm(agora.plusSeconds(refreshExpirationSeconds))
                .revogado(false)
                .criadoEm(agora)
                .build();

        refreshTokenRepository.save(entity);
        return rawToken;
    }

    public UsuarioEntity validarERotacionar(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new AutenticacaoException(MENSAGEM_INVALIDO);
        }

        String hash = calcularHash(rawToken.strip());
        RefreshTokenEntity entity = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new AutenticacaoException(MENSAGEM_INVALIDO));

        LocalDateTime agora = LocalDateTime.now();

        if (entity.isRevogado()) {
            refreshTokenRepository.revogarTodosAtivosPorUsuario(entity.getUsuario().getId(), agora);
            if (auditoriaService != null) {
                try {
                    auditoriaService.registrarComUsuario(
                            entity.getUsuario().getId(),
                            AcaoAuditoria.REUSO_REFRESH_TOKEN,
                            "AUTH",
                            entity.getUsuario().getId().toString(),
                            "Reuso de refresh token revogado detectado; todas as sessões foram encerradas.");
                } catch (RuntimeException ignored) {
                    // Garante que a exceção de autenticação seja sempre lançada.
                }
            }
            throw new AutenticacaoException(MENSAGEM_INVALIDO);
        }

        if (entity.getExpiraEm().isBefore(agora) || !entity.getUsuario().isAtivo()) {
            entity.setRevogado(true);
            entity.setRevogadoEm(agora);
            refreshTokenRepository.save(entity);
            throw new AutenticacaoException(MENSAGEM_INVALIDO);
        }

        entity.setRevogado(true);
        entity.setRevogadoEm(agora);
        refreshTokenRepository.save(entity);
        return entity.getUsuario();
    }

    public UUID revogar(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return null;
        }
        String hash = calcularHash(rawToken.strip());
        Optional<RefreshTokenEntity> opt = refreshTokenRepository.findByTokenHash(hash);
        if (opt.isEmpty()) {
            return null;
        }
        RefreshTokenEntity entity = opt.get();
        if (!entity.isRevogado()) {
            entity.setRevogado(true);
            entity.setRevogadoEm(LocalDateTime.now());
            refreshTokenRepository.save(entity);
        }
        return entity.getUsuario().getId();
    }

    public void revogarTodosDoUsuario(UUID usuarioId) {
        refreshTokenRepository.revogarTodosAtivosPorUsuario(usuarioId, LocalDateTime.now());
    }

    public static String calcularHash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível.", ex);
        }
    }
}
