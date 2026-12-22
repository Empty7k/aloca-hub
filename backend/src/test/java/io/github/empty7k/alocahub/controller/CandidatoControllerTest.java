package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.candidato.CandidatoRequestDTO;
import io.github.empty7k.alocahub.dto.candidato.CandidatoResponseDTO;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.service.CandidatoService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CandidatoController.class)
@Import(SecurityConfig.class)
class CandidatoControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private CandidatoService candidatoService;

    @Test
    void deveExecutarCrudCompletoDeCandidato() throws Exception {
        UUID id = UUID.randomUUID();
        CandidatoRequestDTO req = new CandidatoRequestDTO(
                "João", "joao@email.com", null, null, Senioridade.PLENO, StatusCandidato.EM_ANALISE,
                1, null, null, Set.of(4), null);
        CandidatoResponseDTO res = new CandidatoResponseDTO(
                id, "João", "joao@email.com", null, null, Senioridade.PLENO, StatusCandidato.EM_ANALISE,
                1, null, null, List.of(4), null);

        when(candidatoService.criar(req)).thenReturn(res);
        when(candidatoService.buscarPorId(id)).thenReturn(res);
        when(candidatoService.listar(eq(null), eq(StatusCandidato.EM_ANALISE), any()))
                .thenReturn(new PageImpl<>(List.of(res), PageRequest.of(0, 10), 1));
        when(candidatoService.atualizar(id, req)).thenReturn(res);
        doNothing().when(candidatoService).excluir(id);

        var gestor = jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"));

        mockMvc.perform(post("/candidatos").with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/candidatos/" + id)));

        mockMvc.perform(get("/candidatos/{id}", id).with(gestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("joao@email.com"));

        mockMvc.perform(get("/candidatos").with(gestor).param("status", "EM_ANALISE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome").value("João"));

        mockMvc.perform(put("/candidatos/{id}", id).with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/candidatos/{id}", id).with(gestor))
                .andExpect(status().isNoContent());
    }
}
