package io.github.empty7k.alocahub.service;

import io.github.empty7k.alocahub.dto.auth.CriarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.LoginRequestDTO;
import io.github.empty7k.alocahub.dto.auth.TokenResponseDTO;
import io.github.empty7k.alocahub.dto.auth.UsuarioResponseDTO;
import io.github.empty7k.alocahub.entity.UsuarioEntity;
import io.github.empty7k.alocahub.exception.AutenticacaoException;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.mapper.UsuarioMapper;
import io.github.empty7k.alocahub.repository.UsuarioRepository;
import io.github.empty7k.alocahub.security.JwtTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private static final String MENSAGEM_CREDENCIAIS_INVALIDAS = "Credenciais inválidas.";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    @Transactional(readOnly = true)
    public TokenResponseDTO autenticar(LoginRequestDTO request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        UsuarioEntity usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new AutenticacaoException(MENSAGEM_CREDENCIAIS_INVALIDAS));

        if (!usuario.isAtivo() || !passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            throw new AutenticacaoException(MENSAGEM_CREDENCIAIS_INVALIDAS);
        }

        String token = jwtTokenService.gerarToken(usuario);
        return new TokenResponseDTO(
                token,
                "Bearer",
                jwtTokenService.getExpirationSeconds(),
                UsuarioMapper.toResponseDTO(usuario)
        );
    }

    public UsuarioResponseDTO criarUsuario(CriarUsuarioRequestDTO request) {
        String nome = request.nome().strip();
        String email = request.email().strip().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new RecursoJaExisteException("Já existe um usuário cadastrado com este e-mail.");
        }

        UsuarioEntity usuario = UsuarioEntity.builder()
                .nome(nome)
                .email(email)
                .senhaHash(passwordEncoder.encode(request.senha()))
                .perfil(request.perfil())
                .ativo(true)
                .build();

        return UsuarioMapper.toResponseDTO(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorId(UUID id) {
        UsuarioEntity usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        return UsuarioMapper.toResponseDTO(usuario);
    }
}
