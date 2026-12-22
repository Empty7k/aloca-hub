package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.auditoria.AuditoriaEventoResponseDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.service.AuditoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuditoriaController.class)
@Import(SecurityConfig.class)
class AuditoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditoriaService auditoriaService;

    @Test
    void devePermitirApenasAdminConsultarAuditoria() throws Exception {
        AuditoriaEventoResponseDTO dto = new AuditoriaEventoResponseDTO(
                UUID.randomUUID(), UUID.randomUUID(), AcaoAuditoria.LOGIN_SUCESSO,
                "AUTH", "id-1", "Login realizado.", "127.0.0.1", LocalDateTime.now());
        when(auditoriaService.listar(eq("AUTH"), eq(AcaoAuditoria.LOGIN_SUCESSO), eq(null), any()))
                .thenReturn(new PageImpl<>(List.of(dto), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/auditoria")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/auditoria")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .param("recurso", "AUTH")
                        .param("acao", "LOGIN_SUCESSO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].acao").value("LOGIN_SUCESSO"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }
}
