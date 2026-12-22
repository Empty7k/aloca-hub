package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.curso.CursoRequestDTO;
import io.github.empty7k.alocahub.dto.curso.CursoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.usecase.curso.AtualizarCursoUseCase;
import io.github.empty7k.alocahub.usecase.curso.BuscarCursoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.curso.CriarCursoUseCase;
import io.github.empty7k.alocahub.usecase.curso.ExcluirCursoUseCase;
import io.github.empty7k.alocahub.usecase.curso.ListarCursosUseCase;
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

@WebMvcTest(CursoController.class)
@Import(SecurityConfig.class)
class CursoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CriarCursoUseCase criarCursoUseCase;
    @MockitoBean
    private BuscarCursoPorIdUseCase buscarCursoPorIdUseCase;
    @MockitoBean
    private ListarCursosUseCase listarCursosUseCase;
    @MockitoBean
    private AtualizarCursoUseCase atualizarCursoUseCase;
    @MockitoBean
    private ExcluirCursoUseCase excluirCursoUseCase;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void deveExecutarCrudCompletoDeCurso() throws Exception {
        CursoRequestDTO request = new CursoRequestDTO("Ciência da Computação");
        when(criarCursoUseCase.executar(request)).thenReturn(new CadastroResponseDTO(2));
        when(buscarCursoPorIdUseCase.executar(2)).thenReturn(new CursoResponseDTO(2, "Ciência da Computação"));
        when(listarCursosUseCase.executar(eq(null), any()))
                .thenReturn(new PageImpl<>(List.of(new CursoResponseDTO(2, "Ciência da Computação")), PageRequest.of(0, 10), 1));
        when(atualizarCursoUseCase.executar(2, request)).thenReturn(new CursoResponseDTO(2, "Ciência da Computação"));
        doNothing().when(excluirCursoUseCase).executar(2);

        mockMvc.perform(post("/cursos")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/cursos/2")))
                .andExpect(jsonPath("$.id").value(2));

        mockMvc.perform(get("/cursos/2").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ciência da Computação"));

        mockMvc.perform(get("/cursos").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mockMvc.perform(put("/cursos/2")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));

        mockMvc.perform(delete("/cursos/2").with(admin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deveRetornarProblemDetailEmErros400_404_409() throws Exception {
        CursoRequestDTO request = new CursoRequestDTO("ADS");
        when(criarCursoUseCase.executar(request)).thenThrow(new RecursoJaExisteException("Curso de graduação já existente."));
        when(buscarCursoPorIdUseCase.executar(99)).thenThrow(new RecursoNaoEncontradoException("Curso de graduação não encontrado."));

        mockMvc.perform(post("/cursos")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].campo").value("nome"));

        mockMvc.perform(post("/cursos")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/cursos/99").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
