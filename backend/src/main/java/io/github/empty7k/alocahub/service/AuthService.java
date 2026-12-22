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
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.exception.RequisicaoInvalidaException;
import io.github.empty7k.alocahub.mapper.UsuarioMapper;
import io.github.empty7k.alocahub.repository.UsuarioRepository;
import io.github.empty7k.alocahub.security.JwtTokenService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private static final String MENSAGEM_CREDENCIAIS_INVALIDAS = "Credenciais inválidas.";
    private static final String RECURSO_AUTH = "AUTH";
    private static final String RECURSO_USUARIO = "USUARIO";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final AuditoriaService auditoriaService;

    public TokenResponseDTO autenticar(LoginRequestDTO request) {
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        UsuarioEntity usuario = usuarioRepository.findByEmailIgnoreCase(email).orElse(null);

        if (usuario == null || !usuario.isAtivo() || !passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            auditoriaService.registrarComUsuario(
                    usuario != null ? usuario.getId() : null,
                    AcaoAuditoria.LOGIN_FALHA,
                    RECURSO_AUTH,
                    usuario != null ? usuario.getId().toString() : null,
                    "Tentativa de login rejeitada."
            );
            throw new AutenticacaoException(MENSAGEM_CREDENCIAIS_INVALIDAS);
        }

        String accessToken = jwtTokenService.gerarToken(usuario);
        String refreshToken = refreshTokenService.emitir(usuario);
        auditoriaService.registrarComUsuario(
                usuario.getId(), AcaoAuditoria.LOGIN_SUCESSO, RECURSO_AUTH, usuario.getId().toString(),
                "Login realizado com sucesso."
        );

        return new TokenResponseDTO(
                accessToken,
                refreshToken,
                "Bearer",
                jwtTokenService.getExpirationSeconds(),
                UsuarioMapper.toResponseDTO(usuario)
        );
    }

    public TokenResponseDTO renovarToken(RefreshTokenRequestDTO request) {
        UsuarioEntity usuario = refreshTokenService.validarERotacionar(request.refreshToken());
        String novoAccessToken = jwtTokenService.gerarToken(usuario);
        String novoRefreshToken = refreshTokenService.emitir(usuario);

        auditoriaService.registrarComUsuario(
                usuario.getId(), AcaoAuditoria.TOKEN_REFRESH, RECURSO_AUTH, usuario.getId().toString(),
                "Token renovado com rotação."
        );

        return new TokenResponseDTO(
                novoAccessToken,
                novoRefreshToken,
                "Bearer",
                jwtTokenService.getExpirationSeconds(),
                UsuarioMapper.toResponseDTO(usuario)
        );
    }

    public void logout(RefreshTokenRequestDTO request) {
        UUID usuarioId = refreshTokenService.revogar(request.refreshToken());
        if (usuarioId != null) {
            auditoriaService.registrarComUsuario(
                    usuarioId, AcaoAuditoria.LOGOUT, RECURSO_AUTH, usuarioId.toString(),
                    "Logout realizado e refresh token revogado."
            );
        }
    }

    public void alterarSenha(UUID usuarioId, AlterarSenhaRequestDTO request) {
        UsuarioEntity usuario = buscarEntidadePorId(usuarioId);
        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
            throw new RequisicaoInvalidaException("Senha atual incorreta.");
        }
        if (passwordEncoder.matches(request.novaSenha(), usuario.getSenhaHash())) {
            throw new RequisicaoInvalidaException("A nova senha deve ser diferente da senha atual.");
        }

        usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        usuarioRepository.save(usuario);
        refreshTokenService.revogarTodosDoUsuario(usuarioId);

        auditoriaService.registrarComUsuario(
                usuarioId, AcaoAuditoria.ALTERAR_SENHA, RECURSO_USUARIO, usuarioId.toString(),
                "Senha alterada e sessões anteriores revogadas."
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

        UsuarioEntity salvo = usuarioRepository.save(usuario);
        auditoriaService.registrar(
                AcaoAuditoria.CRIAR, RECURSO_USUARIO, salvo.getId().toString(),
                "Usuário criado com perfil " + salvo.getPerfil().name()
        );
        return UsuarioMapper.toResponseDTO(salvo);
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponseDTO> listarUsuarios(
            String nome,
            PerfilUsuario perfil,
            Boolean ativo,
            Pageable pageable) {
        Specification<UsuarioEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (nome != null && !nome.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("nome")), "%" + nome.strip().toLowerCase(Locale.ROOT) + "%"));
            }
            if (perfil != null) {
                predicates.add(cb.equal(root.get("perfil"), perfil));
            }
            if (ativo != null) {
                predicates.add(cb.equal(root.get("ativo"), ativo));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return usuarioRepository.findAll(spec, pageable).map(UsuarioMapper::toResponseDTO);
    }

    public UsuarioResponseDTO atualizarUsuario(
            UUID id,
            AtualizarUsuarioRequestDTO request,
            UUID usuarioAutenticadoId) {
        UsuarioEntity usuario = buscarEntidadePorId(id);
        String email = request.email().strip().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new RecursoJaExisteException("Já existe um usuário cadastrado com este e-mail.");
        }
        if (id.equals(usuarioAutenticadoId) && !request.ativo()) {
            throw new RequisicaoInvalidaException("Não é permitido desativar o próprio usuário autenticado.");
        }

        usuario.setNome(request.nome().strip());
        usuario.setEmail(email);
        usuario.setPerfil(request.perfil());
        usuario.setAtivo(request.ativo());

        UsuarioEntity salvo = usuarioRepository.save(usuario);
        if (!salvo.isAtivo()) {
            refreshTokenService.revogarTodosDoUsuario(id);
        }

        auditoriaService.registrar(
                AcaoAuditoria.ATUALIZAR, RECURSO_USUARIO, id.toString(),
                "Usuário atualizado (perfil=" + salvo.getPerfil().name() + ", ativo=" + salvo.isAtivo() + ")"
        );
        return UsuarioMapper.toResponseDTO(salvo);
    }

    public void excluirUsuario(UUID id, UUID usuarioAutenticadoId) {
        if (id.equals(usuarioAutenticadoId)) {
            throw new RequisicaoInvalidaException("Não é permitido excluir o próprio usuário autenticado.");
        }
        UsuarioEntity usuario = buscarEntidadePorId(id);
        refreshTokenService.revogarTodosDoUsuario(id);
        usuarioRepository.delete(usuario);

        auditoriaService.registrar(
                AcaoAuditoria.EXCLUIR, RECURSO_USUARIO, id.toString(),
                "Usuário excluído logicamente e tokens revogados."
        );
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorId(UUID id) {
        return UsuarioMapper.toResponseDTO(buscarEntidadePorId(id));
    }

    private UsuarioEntity buscarEntidadePorId(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }
}
