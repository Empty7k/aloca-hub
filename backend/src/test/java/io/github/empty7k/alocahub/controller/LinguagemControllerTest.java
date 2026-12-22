package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.linguagem.LinguagemRequestDTO;
import io.github.empty7k.alocahub.dto.linguagem.LinguagemResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.usecase.linguagem.AtualizarLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.BuscarLinguagemPorIdUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.CriarLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.ExcluirLinguagemUseCase;
import io.github.empty7k.alocahub.usecase.linguagem.ListarLinguagensUseCase;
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

@WebMvcTest(LinguagemController.class)
@Import(SecurityConfig.class)
class LinguagemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private BuscarLinguagemPorIdUseCase buscarLinguagemPorIdUseCase;
    @MockitoBean
    private CriarLinguagemUseCase criarLinguagemUseCase;
    @MockitoBean
    private ListarLinguagensUseCase listarLinguagensUseCase;
    @MockitoBean
    private AtualizarLinguagemUseCase atualizarLinguagemUseCase;
    @MockitoBean
    private ExcluirLinguagemUseCase excluirLinguagemUseCase;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void deveExecutarCrudCompletoDeLinguagem() throws Exception {
        LinguagemRequestDTO request = new LinguagemRequestDTO("Java");
        when(criarLinguagemUseCase.executar(request)).thenReturn(new CadastroResponseDTO(4));
        when(buscarLinguagemPorIdUseCase.executar(4)).thenReturn(new LinguagemResponseDTO(4, "Java"));
        when(listarLinguagensUseCase.executar(eq("ja"), any()))
                .thenReturn(new PageImpl<>(List.of(new LinguagemResponseDTO(4, "Java")), PageRequest.of(0, 10), 1));
        when(atualizarLinguagemUseCase.executar(4, request)).thenReturn(new LinguagemResponseDTO(4, "Java"));
        doNothing().when(excluirLinguagemUseCase).executar(4);

        mockMvc.perform(post("/linguagens")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/linguagens/4")))
                .andExpect(jsonPath("$.id").value(4));

        mockMvc.perform(get("/linguagens/4").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Java"));

        mockMvc.perform(get("/linguagens").with(admin()).param("nome", "ja"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome").value("Java"))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mockMvc.perform(put("/linguagens/4")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/linguagens/4").with(admin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deveRetornarProblemDetailEmErros400_404_409() throws Exception {
        LinguagemRequestDTO request = new LinguagemRequestDTO("Java");
        when(criarLinguagemUseCase.executar(request))
                .thenThrow(new RecursoJaExisteException("Linguagem de programação já existente."));
        when(buscarLinguagemPorIdUseCase.executar(99))
                .thenThrow(new RecursoNaoEncontradoException("Linguagem de programação não encontrada."));

        mockMvc.perform(get("/linguagens").with(admin()).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(post("/linguagens")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/linguagens/99").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
