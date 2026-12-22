package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.auth.AlterarSenhaRequestDTO;
import io.github.empty7k.alocahub.dto.auth.AtualizarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.CriarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.LoginRequestDTO;
import io.github.empty7k.alocahub.dto.auth.RefreshTokenRequestDTO;
import io.github.empty7k.alocahub.dto.auth.TokenResponseDTO;
import io.github.empty7k.alocahub.dto.auth.UsuarioResponseDTO;
import io.github.empty7k.alocahub.enums.PerfilUsuario;
import io.github.empty7k.alocahub.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação e Usuários", description = "Login JWT, refresh token, logout e gestão de usuários")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuário e obter access token e refresh token")
    public ResponseEntity<TokenResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.autenticar(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar tokens usando refresh token (com rotação)")
    public ResponseEntity<TokenResponseDTO> refresh(@Valid @RequestBody RefreshTokenRequestDTO request) {
        return ResponseEntity.ok(authService.renovarToken(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revogar refresh token (logout)")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequestDTO request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar perfil do usuário autenticado")
    public ResponseEntity<UsuarioResponseDTO> me(@AuthenticationPrincipal Jwt jwt) {
        UUID usuarioId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(authService.buscarPorId(usuarioId));
    }

    @PatchMapping("/me/senha")
    @Operation(summary = "Alterar a senha do usuário autenticado")
    public ResponseEntity<Void> alterarSenha(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AlterarSenhaRequestDTO request) {
        UUID usuarioId = UUID.fromString(jwt.getSubject());
        authService.alterarSenha(usuarioId, request);
        return ResponseEntity.noContent().build();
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

    @GetMapping("/usuarios")
    @Operation(summary = "Listar usuários com paginação e filtros (somente ADMIN)")
    public ResponseEntity<PagedModel<UsuarioResponseDTO>> listarUsuarios(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome,
            @RequestParam(name = "perfil", required = false) PerfilUsuario perfil,
            @RequestParam(name = "ativo", required = false) Boolean ativo) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "nome"));
        return ResponseEntity.ok(new PagedModel<>(authService.listarUsuarios(nome, perfil, ativo, pageable)));
    }

    @GetMapping("/usuarios/{id}")
    @Operation(summary = "Consultar usuário por ID (somente ADMIN)")
    public ResponseEntity<UsuarioResponseDTO> buscarUsuario(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(authService.buscarPorId(id));
    }

    @PutMapping("/usuarios/{id}")
    @Operation(summary = "Atualizar usuário (somente ADMIN)")
    public ResponseEntity<UsuarioResponseDTO> atualizarUsuario(
            @PathVariable("id") UUID id,
            @Valid @RequestBody AtualizarUsuarioRequestDTO request,
            @AuthenticationPrincipal Jwt jwt) {
        UUID autenticadoId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(authService.atualizarUsuario(id, request, autenticadoId));
    }

    @DeleteMapping("/usuarios/{id}")
    @Operation(summary = "Excluir usuário logicamente (somente ADMIN)")
    public ResponseEntity<Void> excluirUsuario(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        UUID autenticadoId = UUID.fromString(jwt.getSubject());
        authService.excluirUsuario(id, autenticadoId);
        return ResponseEntity.noContent().build();
    }
}
