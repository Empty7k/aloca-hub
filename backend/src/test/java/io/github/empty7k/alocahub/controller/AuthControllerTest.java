package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.auth.AlterarSenhaRequestDTO;
import io.github.empty7k.alocahub.dto.auth.AtualizarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.CriarUsuarioRequestDTO;
import io.github.empty7k.alocahub.dto.auth.LoginRequestDTO;
import io.github.empty7k.alocahub.dto.auth.RefreshTokenRequestDTO;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
    void devePermitirLoginRefreshELogoutPublicos() throws Exception {
        UUID id = UUID.randomUUID();
        LoginRequestDTO req = new LoginRequestDTO("admin@alocahub.local", "SenhaForte123");
        UsuarioResponseDTO usuario = new UsuarioResponseDTO(id, "Admin", "admin@alocahub.local", PerfilUsuario.ADMIN, true);
        TokenResponseDTO tokenRes = new TokenResponseDTO("jwt-token", "rt-token", "Bearer", 3600, usuario);

        when(authService.autenticar(req)).thenReturn(tokenRes);
        when(authService.renovarToken(new RefreshTokenRequestDTO("rt-token"))).thenReturn(tokenRes);
        doNothing().when(authService).logout(new RefreshTokenRequestDTO("rt-token"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(jsonPath("$.accessToken").value("jwt-token"))
                .andExpect(jsonPath("$.refreshToken").value("rt-token"));

        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"rt-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("jwt-token"));

        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"rt-token\"}"))
                .andExpect(status().isNoContent());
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
    void deveAplicarRbacEGerenciarUsuarios() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        CriarUsuarioRequestDTO novoUsuario = new CriarUsuarioRequestDTO(
                "Recrutador", "rec@alocahub.local", "SenhaForte123", PerfilUsuario.RECRUTADOR);
        AtualizarUsuarioRequestDTO atualizar = new AtualizarUsuarioRequestDTO(
                "Recrutador 2", "rec@alocahub.local", PerfilUsuario.GESTOR, true);
        UsuarioResponseDTO response = new UsuarioResponseDTO(id, "Recrutador", "rec@alocahub.local", PerfilUsuario.RECRUTADOR, true);

        when(authService.criarUsuario(novoUsuario)).thenReturn(response);
        when(authService.listarUsuarios(eq(null), eq(null), eq(null), any()))
                .thenReturn(new PageImpl<>(List.of(response), PageRequest.of(0, 10), 1));
        when(authService.atualizarUsuario(id, atualizar, adminId)).thenReturn(response);
        doNothing().when(authService).excluirUsuario(id, adminId);

        var adminJwt = jwt().jwt(j -> j.subject(adminId.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));

        mockMvc.perform(post("/auth/usuarios")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_RECRUTADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoUsuario)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/auth/usuarios").with(adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(novoUsuario)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/auth/usuarios/" + id)));

        mockMvc.perform(get("/auth/usuarios").with(adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("rec@alocahub.local"));

        mockMvc.perform(put("/auth/usuarios/{id}", id).with(adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(atualizar)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/auth/usuarios/{id}", id).with(adminJwt))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/cargos")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Dev\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveConsultarMeEAlterarSenha() throws Exception {
        UUID id = UUID.randomUUID();
        when(authService.buscarPorId(id))
                .thenReturn(new UsuarioResponseDTO(id, "Admin", "admin@alocahub.local", PerfilUsuario.ADMIN, true));
        doNothing().when(authService).alterarSenha(eq(id), any(AlterarSenhaRequestDTO.class));

        var userJwt = jwt().jwt(j -> j.subject(id.toString()));

        mockMvc.perform(get("/auth/me").with(userJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));

        mockMvc.perform(patch("/auth/me/senha").with(userJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\":\"Atual123!\",\"novaSenha\":\"NovaSenha123!\"}"))
                .andExpect(status().isNoContent());
    }
}
