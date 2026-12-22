package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.alocacao.AlocacaoRequestDTO;
import io.github.empty7k.alocahub.dto.alocacao.AlocacaoResponseDTO;
import io.github.empty7k.alocahub.dto.alocacao.EncerrarAlocacaoRequestDTO;
import io.github.empty7k.alocahub.enums.StatusAlocacao;
import io.github.empty7k.alocahub.service.AlocacaoService;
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

@WebMvcTest(AlocacaoController.class)
@Import(SecurityConfig.class)
class AlocacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private AlocacaoService alocacaoService;

    @Test
    void deveAplicarRbacEEncerrarAlocacao() throws Exception {
        UUID id = UUID.randomUUID();
        UUID colabId = UUID.randomUUID();
        UUID empId = UUID.randomUUID();
        LocalDate inicio = LocalDate.of(2026, 12, 1);
        LocalDate fim = LocalDate.of(2026, 12, 20);

        AlocacaoRequestDTO req = new AlocacaoRequestDTO(
                colabId, empId, "Plataforma", "Dev", 100, inicio, null, StatusAlocacao.ATIVA, null);
        AlocacaoResponseDTO ativa = new AlocacaoResponseDTO(
                id, colabId, empId, "Plataforma", "Dev", 100, inicio, null, null, StatusAlocacao.ATIVA, null);
        AlocacaoResponseDTO encerrada = new AlocacaoResponseDTO(
                id, colabId, empId, "Plataforma", "Dev", 100, inicio, null, fim, StatusAlocacao.ENCERRADA, null);

        when(alocacaoService.criar(req)).thenReturn(ativa);
        when(alocacaoService.listar(eq(colabId), eq(null), eq(StatusAlocacao.ATIVA), any()))
                .thenReturn(new PageImpl<>(List.of(ativa), PageRequest.of(0, 10), 1));
        when(alocacaoService.encerrar(eq(id), any(EncerrarAlocacaoRequestDTO.class))).thenReturn(encerrada);
        when(alocacaoService.ativar(id)).thenReturn(ativa);
        doNothing().when(alocacaoService).excluir(id);

        var visualizador = jwt().authorities(new SimpleGrantedAuthority("ROLE_VISUALIZADOR"));
        var recrutador = jwt().authorities(new SimpleGrantedAuthority("ROLE_RECRUTADOR"));
        var gestor = jwt().authorities(new SimpleGrantedAuthority("ROLE_GESTOR"));

        // VISUALIZADOR não pode criar
        mockMvc.perform(post("/alocacoes").with(visualizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // RECRUTADOR pode criar, mas não pode excluir
        mockMvc.perform(post("/alocacoes").with(recrutador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/alocacoes/" + id)));

        mockMvc.perform(delete("/alocacoes/{id}", id).with(recrutador))
                .andExpect(status().isForbidden());

        // GESTOR lista, encerra e exclui
        mockMvc.perform(get("/alocacoes").with(gestor)
                        .param("colaboradorId", colabId.toString())
                        .param("status", "ATIVA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].projeto").value("Plataforma"));

        mockMvc.perform(patch("/alocacoes/{id}/ativar", id).with(gestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVA"));

        mockMvc.perform(patch("/alocacoes/{id}/encerrar", id).with(gestor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EncerrarAlocacaoRequestDTO(fim))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENCERRADA"));

        mockMvc.perform(delete("/alocacoes/{id}", id).with(gestor))
                .andExpect(status().isNoContent());
    }
}
