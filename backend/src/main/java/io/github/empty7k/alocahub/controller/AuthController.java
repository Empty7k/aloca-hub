package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.auth.CriarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.LoginRequestDTO;
import io.github.empty7k.alocahub.dto.auth.TokenResponseDTO;
import io.github.empty7k.alocahub.dto.auth.UsuarioResponseDTO;
import io.github.empty7k.alocahub.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação", description = "Login JWT e gerenciamento de usuários")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuário e obter token JWT")
    public ResponseEntity<TokenResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.autenticar(request));
    }

    @PostMapping("/usuarios")
    @Operation(summary = "Cadastrar novo usuário (somente ADMIN)")
    public ResponseEntity<UsuarioResponseDTO> criarUsuario(@Valid @RequestBody CriarUsuarioRequestDTO request) {
        UsuarioResponseDTO criado = authService.criarUsuario(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar perfil do usuário autenticado")
    public ResponseEntity<UsuarioResponseDTO> me(@AuthenticationPrincipal Jwt jwt) {
        UUID usuarioId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(authService.buscarPorId(usuarioId));
    }
}
