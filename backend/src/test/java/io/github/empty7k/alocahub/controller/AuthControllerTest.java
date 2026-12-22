package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.auth.CriarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.LoginRequestDTO;
import io.github.empty7k.alocahub.dto.auth.TokenResponseDTO;
import io.github.empty7k.alocahub.dto.auth.UsuarioResponseDTO;
import io.github.empty7k.alocahub.enums.PerfilUsuario;
import io.github.empty7k.alocahub.exception.AutenticacaoException;
import io.github.empty7k.alocahub.service.AuthService;
import io.github.empty7k.alocahub.usecase.cargo.AtualizarCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ConsultarCargoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.cargo.CriarCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ExcluirCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ListarCargosUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AuthController.class, CargoController.class})
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private CriarCargoUseCase criarCargoUseCase;
    @MockitoBean
    private ConsultarCargoPorIdUseCase consultarCargoPorIdUseCase;
    @MockitoBean
    private ListarCargosUseCase listarCargosUseCase;
    @MockitoBean
    private AtualizarCargoUseCase atualizarCargoUseCase;
    @MockitoBean
    private ExcluirCargoUseCase excluirCargoUseCase;

    @Test
    void devePermitirLoginPublicoERetornarHeadersDeSeguranca() throws Exception {
        UUID id = UUID.randomUUID();
        LoginRequestDTO req = new LoginRequestDTO("admin@alocahub.local", "SenhaForte123");
        UsuarioResponseDTO usuario = new UsuarioResponseDTO(id, "Admin", "admin@alocahub.local", PerfilUsuario.ADMIN, true);
        when(authService.autenticar(req)).thenReturn(new TokenResponseDTO("jwt-token", "Bearer", 3600, usuario));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void deveRetornar401EmLoginInvalidoERotaProtegidaSemToken() throws Exception {
        LoginRequestDTO req = new LoginRequestDTO("admin@alocahub.local", "errada");
        when(authService.autenticar(req)).thenThrow(new AutenticacaoException("Credenciais inválidas."));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/cargos"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void deveAplicarRbacEmUsuariosECargos() throws Exception {
        UUID id = UUID.randomUUID();
        CriarUsuarioRequestDTO novoUsuario = new CriarUsuarioRequestDTO(
                "Recrutador", "rec@alocahub.local", "SenhaForte123", PerfilUsuario.RECRUTADOR);
        UsuarioResponseDTO response = new UsuarioResponseDTO(id, "Recrutador", "rec@alocahub.local", PerfilUsuario.RECRUTADOR, true);
        when(authService.criarUsuario(novoUsuario)).thenReturn(response);

        mockMvc.perform(post("/auth/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoUsuario)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/auth/usuarios")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_RECRUTADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoUsuario)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(post("/auth/usuarios")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoUsuario)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/auth/usuarios/" + id)));

        mockMvc.perform(post("/cargos")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Dev\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveRetornarPerfilDoUsuarioAutenticadoEmMe() throws Exception {
        UUID id = UUID.randomUUID();
        when(authService.buscarPorId(id))
                .thenReturn(new UsuarioResponseDTO(id, "Admin", "admin@alocahub.local", PerfilUsuario.ADMIN, true));

        mockMvc.perform(get("/auth/me")
                        .with(jwt().jwt(j -> j.subject(id.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.email").value("admin@alocahub.local"));
    }
}
