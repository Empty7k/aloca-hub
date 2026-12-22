package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.candidatura.AtualizarEtapaCandidaturaRequestDTO;
import io.github.empty7k.alocahub.dto.candidatura.CandidaturaRequestDTO;
import io.github.empty7k.alocahub.dto.candidatura.CandidaturaResponseDTO;
import io.github.empty7k.alocahub.enums.EtapaProcessoSeletivo;
import io.github.empty7k.alocahub.service.CandidaturaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CandidaturaController.class)
@Import(SecurityConfig.class)
class CandidaturaControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private CandidaturaService candidaturaService;

    @Test
    void deveCriarEAtualizarEtapaDaCandidatura() throws Exception {
        UUID id = UUID.randomUUID();
        UUID vagaId = UUID.randomUUID();
        UUID candId = UUID.randomUUID();
        CandidaturaRequestDTO req = new CandidaturaRequestDTO(vagaId, candId, null);
        AtualizarEtapaCandidaturaRequestDTO etapaReq =
                new AtualizarEtapaCandidaturaRequestDTO(EtapaProcessoSeletivo.APROVADO, "Aprovado");

        when(candidaturaService.criar(req)).thenReturn(new CandidaturaResponseDTO(
                id, vagaId, candId, EtapaProcessoSeletivo.TRIAGEM, null, LocalDateTime.now()));
        when(candidaturaService.atualizarEtapa(id, etapaReq)).thenReturn(new CandidaturaResponseDTO(
                id, vagaId, candId, EtapaProcessoSeletivo.APROVADO, "Aprovado", LocalDateTime.now()));

        var recrutador = jwt().authorities(new SimpleGrantedAuthority("ROLE_RECRUTADOR"));

        mockMvc.perform(post("/candidaturas").with(recrutador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/candidaturas/" + id)));

        mockMvc.perform(patch("/candidaturas/{id}/etapa", id).with(recrutador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(etapaReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etapa").value("APROVADO"));
    }
}
