package io.github.empty7k.alocahub.security;

import io.github.empty7k.alocahub.entity.UsuarioEntity;
import io.github.empty7k.alocahub.enums.PerfilUsuario;
import io.github.empty7k.alocahub.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${security.bootstrap.admin-email:}")
    private String adminEmail;

    @Value("${security.bootstrap.admin-password:}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        String email = adminEmail.strip().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        UsuarioEntity admin = UsuarioEntity.builder()
                .nome("Administrador")
                .email(email)
                .senhaHash(passwordEncoder.encode(adminPassword))
                .perfil(PerfilUsuario.ADMIN)
                .ativo(true)
                .build();
        usuarioRepository.save(admin);
        log.info("Usuário administrador inicial criado via bootstrap.");
    }
}
