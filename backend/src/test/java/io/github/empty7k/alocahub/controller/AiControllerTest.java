package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.ai.AiIndexacaoService;
import io.github.empty7k.alocahub.ai.AiRagService;
import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.ai.AiAskRequestDTO;
import io.github.empty7k.alocahub.dto.ai.AiAskResponseDTO;
import io.github.empty7k.alocahub.dto.ai.AiFonteDTO;
import io.github.empty7k.alocahub.dto.ai.AiReindexacaoResponseDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AiController.class)
@Import(SecurityConfig.class)
class AiControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private AiRagService aiRagService;
    @MockitoBean private AiIndexacaoService aiIndexacaoService;

    @Test
    void deveExigirAutenticacaoEValidarPayloadEmAsk() throws Exception {
        AiAskRequestDTO req = new AiAskRequestDTO("Quem conhece Java?", "COLABORADOR", null, 3);
        AiAskResponseDTO res = new AiAskResponseDTO(
                "Gabriel conhece Java.",
                true,
                List.of(new AiFonteDTO("doc-1", "COLABORADOR", "uuid-1", "Gabriel", 0.91, Map.of())),
                120L,
                80,
                20,
                100
        );
        when(aiRagService.perguntar(any())).thenReturn(res);

        mockMvc.perform(post("/api/ai/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/ai/ask")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/ai/ask")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundamentada").value(true))
                .andExpect(jsonPath("$.fontes[0].titulo").value("Gabriel"));
    }

    @Test
    void deveRestringirReindexarParaAdminEGestor() throws Exception {
        when(aiIndexacaoService.reindexarTudo())
                .thenReturn(new AiReindexacaoResponseDTO(4, 4, 3, 11, 250L));

        mockMvc.perform(post("/api/ai/reindexar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/ai/reindexar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_RECRUTADOR"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/ai/reindexar")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDocumentos").value(11));
    }
}
