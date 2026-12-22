package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.cargo.CargoRequestDTO;
import io.github.empty7k.alocahub.dto.cargo.CargoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.usecase.cargo.AtualizarCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ConsultarCargoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.cargo.CriarCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ExcluirCargoUseCase;
import io.github.empty7k.alocahub.usecase.cargo.ListarCargosUseCase;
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

@WebMvcTest(CargoController.class)
@Import(SecurityConfig.class)
class CargoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CriarCargoUseCase criarCargoUseCase;
    @MockitoBean
    private ConsultarCargoPorIdUseCase consultarCargoPorIdUseCase;
    @MockitoBean
    private ListarCargosUseCase listarCargosUseCase;
    @MockitoBean
    private AtualizarCargoUseCase atualizarCargoUseCase;
    @MockitoBean
    private ExcluirCargoUseCase excluirCargoUseCase;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void deveCriarCargoRetornando201ELocation() throws Exception {
        CargoRequestDTO request = new CargoRequestDTO("Tech Lead");
        when(criarCargoUseCase.executar(request)).thenReturn(new CadastroResponseDTO(1));

        mockMvc.perform(post("/cargos")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/cargos/1")))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void deveRetornarProblemDetail400AoCriarInvalido() throws Exception {
        mockMvc.perform(post("/cargos")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[0].campo").value("nome"));
    }

    @Test
    void deveRetornarProblemDetail409AoDuplicar() throws Exception {
        CargoRequestDTO request = new CargoRequestDTO("Dev");
        when(criarCargoUseCase.executar(request)).thenThrow(new RecursoJaExisteException("Cargo já existente."));

        mockMvc.perform(post("/cargos")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Cargo já existente."));
    }

    @Test
    void deveBuscarPorIdERetornar404QuandoNaoExistir() throws Exception {
        when(consultarCargoPorIdUseCase.executar(1)).thenReturn(new CargoResponseDTO(1, "Dev"));
        when(consultarCargoPorIdUseCase.executar(99)).thenThrow(new RecursoNaoEncontradoException("Cargo não encontrado."));

        mockMvc.perform(get("/cargos/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Dev"));

        mockMvc.perform(get("/cargos/99").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void deveListarPaginadoComPagedModelEValidarParametros() throws Exception {
        when(listarCargosUseCase.executar(eq("dev"), any()))
                .thenReturn(new PageImpl<>(List.of(new CargoResponseDTO(1, "Dev")), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/cargos").with(admin()).param("page", "0").param("size", "5").param("nome", "dev"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome").value("Dev"))
                .andExpect(jsonPath("$.page.size").value(5))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mockMvc.perform(get("/cargos").with(admin()).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/cargos").with(admin()).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void deveAtualizarEExcluirCargo() throws Exception {
        CargoRequestDTO request = new CargoRequestDTO("Arquiteto");
        when(atualizarCargoUseCase.executar(1, request)).thenReturn(new CargoResponseDTO(1, "Arquiteto"));
        doNothing().when(excluirCargoUseCase).executar(1);

        mockMvc.perform(put("/cargos/1")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Arquiteto"));

        mockMvc.perform(delete("/cargos/1").with(admin()))
                .andExpect(status().isNoContent());
    }
}
