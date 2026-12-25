package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.colaborador.ColaboradorRequestDTO;
import io.github.empty7k.alocahub.dto.colaborador.ColaboradorResponseDTO;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.service.ColaboradorService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ColaboradorController.class)
@Import(SecurityConfig.class)
class ColaboradorControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private ColaboradorService colaboradorService;

    @Test
    void deveExecutarCrudCompletoDeColaborador() throws Exception {
        UUID id = UUID.randomUUID();
        LocalDate admissao = LocalDate.of(2026, 12, 1);
        ColaboradorRequestDTO req = new ColaboradorRequestDTO(
                "Ana", "ana@empresa.com", null, 1, null, null, Senioridade.SENIOR,
                StatusColaborador.DISPONIVEL, admissao, Set.of(4));
        ColaboradorResponseDTO res = new ColaboradorResponseDTO(
                id, "Ana", "ana@empresa.com", null, 1, null, null, Senioridade.SENIOR,
                StatusColaborador.DISPONIVEL, admissao, List.of(4), 60);

        when(colaboradorService.criar(req)).thenReturn(res);
        when(colaboradorService.buscarPorId(id)).thenReturn(res);
        when(colaboradorService.listar(
                eq(null), eq(StatusColaborador.DISPONIVEL), eq(Senioridade.SENIOR), eq(1), eq(null), eq(4), any()))
                .thenReturn(new PageImpl<>(List.of(res), PageRequest.of(0, 10), 1));
        when(colaboradorService.atualizar(id, req)).thenReturn(res);
        doNothing().when(colaboradorService).excluir(id);

        var gestor = jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"));

        mockMvc.perform(post("/colaboradores").with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/colaboradores/" + id)));

        mockMvc.perform(get("/colaboradores/{id}", id).with(gestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailCorporativo").value("ana@empresa.com"))
                .andExpect(jsonPath("$.ocupacaoAtualPercentual").value(60));

        mockMvc.perform(get("/colaboradores").with(gestor)
                        .param("status", "DISPONIVEL")
                        .param("senioridade", "SENIOR")
                        .param("cargoId", "1")
                        .param("linguagemId", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome").value("Ana"))
                .andExpect(jsonPath("$.content[0].ocupacaoAtualPercentual").value(60));

        mockMvc.perform(put("/colaboradores/{id}", id).with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/colaboradores/{id}", id).with(gestor))
                .andExpect(status().isNoContent());
    }
}
