package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.vaga.MatchProfissionalDTO;
import io.github.empty7k.alocahub.dto.vaga.MatchingVagaResponseDTO;
import io.github.empty7k.alocahub.dto.vaga.VagaRequestDTO;
import io.github.empty7k.alocahub.dto.vaga.VagaResponseDTO;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.service.MatchingService;
import io.github.empty7k.alocahub.service.VagaService;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VagaController.class)
@Import(SecurityConfig.class)
class VagaControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private VagaService vagaService;
    @MockitoBean
    private MatchingService matchingService;

    @Test
    void deveExecutarFluxoDeVagaEMatchingComRbac() throws Exception {
        UUID id = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        VagaRequestDTO req = new VagaRequestDTO(
                empId, 1, 2, "Dev Java", null, Senioridade.SENIOR, 1, StatusVaga.ABERTA,
                LocalDate.of(2026, 12, 1), null, Set.of(4));
        VagaResponseDTO res = new VagaResponseDTO(
                id, empId, 1, 2, "Dev Java", null, Senioridade.SENIOR, 1, StatusVaga.ABERTA,
                LocalDate.of(2026, 12, 1), null, List.of(4));
        MatchingVagaResponseDTO matching = new MatchingVagaResponseDTO(
                id, "Dev Java",
                List.of(new MatchProfissionalDTO(UUID.randomUUID(), "Ana", "CANDIDATO", Senioridade.SENIOR, 2, List.of(4), 100)),
                List.of());

        when(vagaService.criar(req)).thenReturn(res);
        when(vagaService.listar(eq(null), eq(null), eq(null), eq(null), any()))
                .thenReturn(new PageImpl<>(List.of(res), PageRequest.of(0, 10), 1));
        when(vagaService.fechar(id)).thenReturn(new VagaResponseDTO(
                id, empId, 1, 2, "Dev Java", null, Senioridade.SENIOR, 1, StatusVaga.FECHADA,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 22), List.of(4)));
        when(matchingService.calcularMatching(id, 50)).thenReturn(matching);
        doNothing().when(vagaService).excluir(id);

        var recrutador = jwt().authorities(new SimpleGrantedAuthority("ROLE_RECRUTADOR"));
        var gestor = jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"));

        mockMvc.perform(post("/vagas").with(recrutador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/vagas/" + id)));

        mockMvc.perform(get("/vagas/{id}/matching", id).with(recrutador).param("minScore", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidatos[0].score").value(100));

        mockMvc.perform(patch("/vagas/{id}/fechar", id).with(recrutador))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FECHADA"));

        mockMvc.perform(delete("/vagas/{id}", id).with(recrutador))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/vagas/{id}", id).with(gestor))
                .andExpect(status().isNoContent());
    }
}
