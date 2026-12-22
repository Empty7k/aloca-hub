package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaRequestDTO;
import io.github.empty7k.alocahub.dto.trilha.TrilhaResponseDTO;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.usecase.trilha.AtualizarTrilhaUseCase;
import io.github.empty7k.alocahub.usecase.trilha.CadastrarTrilhaUseCase;
import io.github.empty7k.alocahub.usecase.trilha.ConsultarTrilhaPorIdUseCase;
import io.github.empty7k.alocahub.usecase.trilha.ExcluirTrilhaUseCase;
import io.github.empty7k.alocahub.usecase.trilha.ListarTrilhasUseCase;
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

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TrilhaController.class)
@Import(SecurityConfig.class)
class TrilhaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AtualizarTrilhaUseCase atualizarTrilhaUseCase;
    @MockitoBean
    private ConsultarTrilhaPorIdUseCase consultarTrilhaPorId;
    @MockitoBean
    private CadastrarTrilhaUseCase cadastrarTrilhaUseCase;
    @MockitoBean
    private ListarTrilhasUseCase listarTrilhasUseCase;
    @MockitoBean
    private ExcluirTrilhaUseCase excluirTrilhaUseCase;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void deveExecutarCrudCompletoDeTrilha() throws Exception {
        TrilhaRequestDTO request = new TrilhaRequestDTO("Backend", "Desenvolvimento Back-end");
        TrilhaResponseDTO response = new TrilhaResponseDTO(2, "Backend", "Desenvolvimento Back-end");

        when(cadastrarTrilhaUseCase.executar(request)).thenReturn(new CadastroResponseDTO(2));
        when(consultarTrilhaPorId.executar(2)).thenReturn(response);
        when(listarTrilhasUseCase.executar(eq(null), any()))
                .thenReturn(new PageImpl<>(List.of(response), PageRequest.of(0, 10), 1));
        when(atualizarTrilhaUseCase.executar(2, request)).thenReturn(response);
        doNothing().when(excluirTrilhaUseCase).executar(2);

        mockMvc.perform(post("/trilhas")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/trilhas/2")))
                .andExpect(jsonPath("$.id").value(2));

        mockMvc.perform(get("/trilhas/2").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Backend"));

        mockMvc.perform(get("/trilhas").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome").value("Backend"))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mockMvc.perform(put("/trilhas/2")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value("Desenvolvimento Back-end"));

        mockMvc.perform(delete("/trilhas/2").with(admin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deveRetornarProblemDetailEmErros400_404_409() throws Exception {
        TrilhaRequestDTO request = new TrilhaRequestDTO("Backend", "Desc");
        when(cadastrarTrilhaUseCase.executar(request))
                .thenThrow(new RecursoJaExisteException("Trilha de desenvolvimento já existente."));
        when(consultarTrilhaPorId.executar(99))
                .thenThrow(new RecursoNaoEncontradoException("Trilha de desenvolvimento não encontrada."));

        mockMvc.perform(post("/trilhas")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"descricao\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors", hasSize(2)));

        mockMvc.perform(post("/trilhas")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/trilhas/99").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
