package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.dashboard.DashboardResumoResponseDTO;
import io.github.empty7k.alocahub.service.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
@Import(SecurityConfig.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private DashboardService dashboardService;

    @Test
    void deveRetornarResumoDoDashboardParaUsuarioAutenticado() throws Exception {
        when(dashboardService.obterResumo(30)).thenReturn(new DashboardResumoResponseDTO(
                2, 8, 5, 2, 3, 60.0, 4, 3, 1,
                Map.of("SENIOR", 3L), Map.of("EM_ANALISE", 5L), List.of(), 1, 2));

        mockMvc.perform(get("/dashboard/resumo"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/dashboard/resumo")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taxaOcupacaoPercentual").value(60.0))
                .andExpect(jsonPath("$.vagasAbertas").value(4))
                .andExpect(jsonPath("$.colaboradoresParcialmenteAlocados").value(1))
                .andExpect(jsonPath("$.colaboradoresTotalmenteAlocados").value(2));
    }
}
