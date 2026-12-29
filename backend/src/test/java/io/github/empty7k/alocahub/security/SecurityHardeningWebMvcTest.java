package io.github.empty7k.alocahub.security;

import io.github.empty7k.alocahub.ai.AiIndexacaoService;
import io.github.empty7k.alocahub.ai.AiRagService;
import io.github.empty7k.alocahub.ai.AlocacaoSimulacaoService;
import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.controller.AiController;
import io.github.empty7k.alocahub.controller.AuditoriaController;
import io.github.empty7k.alocahub.controller.CandidatoController;
import io.github.empty7k.alocahub.controller.CandidaturaController;
import io.github.empty7k.alocahub.controller.VagaController;
import io.github.empty7k.alocahub.dto.vaga.MatchProfissionalDTO;
import io.github.empty7k.alocahub.dto.vaga.MatchingVagaResponseDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.service.AuditoriaService;
import io.github.empty7k.alocahub.service.CandidatoService;
import io.github.empty7k.alocahub.service.CandidaturaService;
import io.github.empty7k.alocahub.service.MatchingService;
import io.github.empty7k.alocahub.service.VagaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        CandidatoController.class,
        CandidaturaController.class,
        VagaController.class,
        AuditoriaController.class,
        AiController.class
})
@Import(SecurityConfig.class)
class SecurityHardeningWebMvcTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private CandidatoService candidatoService;
    @MockitoBean private CandidaturaService candidaturaService;
    @MockitoBean private VagaService vagaService;
    @MockitoBean private MatchingService matchingService;
    @MockitoBean private AuditoriaService auditoriaService;
    @MockitoBean private AiRagService aiRagService;
    @MockitoBean private AiIndexacaoService aiIndexacaoService;
    @MockitoBean private AlocacaoSimulacaoService alocacaoSimulacaoService;

    @Test
    void deveBloquearVisualizadorEmRotasDeRecrutamentoAuditoriaEIaSensivel() throws Exception {
        var visualizador = jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR"));

        mockMvc.perform(get("/candidatos").with(visualizador))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/candidaturas").with(visualizador))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/auditoria").with(visualizador))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/ai/reindexar").with(visualizador))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/ai/simular-alocacao").with(visualizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        verify(auditoriaService, atLeastOnce()).registrar(
                eq(AcaoAuditoria.ACESSO_NEGADO),
                eq("SEGURANCA"),
                isNull(),
                anyString());
    }

    @Test
    void deveRejeitarLinkedinUrlComEsquemaPerigoso() throws Exception {
        var gestor = jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"));

        mockMvc.perform(post("/candidatos").with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Candidato XSS",
                                  "email": "xss@example.com",
                                  "linkedinUrl": "javascript:alert(1)",
                                  "senioridade": "PLENO"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/candidatos").with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Candidato Data",
                                  "email": "data@example.com",
                                  "linkedinUrl": "data:text/html,<script>alert(1)</script>",
                                  "senioridade": "PLENO"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveOmitirCandidatosNoMatchingParaVisualizadorEManterParaGestor() throws Exception {
        UUID vagaId = UUID.randomUUID();
        MatchingVagaResponseDTO dto = new MatchingVagaResponseDTO(
                vagaId,
                "Dev Java Sênior",
                List.of(new MatchProfissionalDTO(UUID.randomUUID(), "Candidato Privado", "CANDIDATO", Senioridade.SENIOR, 2, List.of(4), 92)),
                List.of(new MatchProfissionalDTO(UUID.randomUUID(), "Colaborador Interno", "COLABORADOR", Senioridade.SENIOR, 2, List.of(4), 95))
        );
        when(matchingService.calcularMatching(vagaId, 50)).thenReturn(dto);

        mockMvc.perform(get("/vagas/{id}/matching", vagaId)
                        .param("minScore", "50")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidatos", hasSize(0)))
                .andExpect(jsonPath("$.colaboradoresDisponiveis", hasSize(1)));

        mockMvc.perform(get("/vagas/{id}/matching", vagaId)
                        .param("minScore", "50")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidatos", hasSize(1)))
                .andExpect(jsonPath("$.colaboradoresDisponiveis", hasSize(1)));
    }

    @Test
    void deveEnviarCabecalhosDefensivosESanitizarCorrelationId() throws Exception {
        String malicioso = "evil space!@#<>header";
        mockMvc.perform(get("/candidatos")
                        .header(CorrelationIdFilter.HEADER_NAME, malicioso))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"))
                .andExpect(header().string("Permissions-Policy", "geolocation=(), microphone=(), camera=()"))
                .andExpect(header().string(CorrelationIdFilter.HEADER_NAME, not(malicioso)));
    }

    @Test
    void deveValidarLimitesDePayloadEmAiAsk() throws Exception {
        var gestor = jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"));
        String perguntaGigante = "a".repeat(1001);

        mockMvc.perform(post("/api/ai/ask").with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"" + perguntaGigante + "\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/ai/ask").with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"Ok\",\"topK\":0}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/ai/ask").with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"Ok\",\"topK\":11}"))
                .andExpect(status().isBadRequest());
    }
}
