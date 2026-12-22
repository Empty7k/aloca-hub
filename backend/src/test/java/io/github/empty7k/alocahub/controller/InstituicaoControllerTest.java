package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.config.SecurityConfig;
import io.github.empty7k.alocahub.dto.instituicao.ErroImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.dto.instituicao.ImportacaoInstituicaoResponseDTO;
import io.github.empty7k.alocahub.dto.instituicao.InstituicaoRequestDTO;
import io.github.empty7k.alocahub.dto.instituicao.InstituicaoResponseDTO;
import io.github.empty7k.alocahub.dto.response.CadastroResponseDTO;
import io.github.empty7k.alocahub.enums.StatusImportacao;
import io.github.empty7k.alocahub.exception.RecursoJaExisteException;
import io.github.empty7k.alocahub.exception.RecursoNaoEncontradoException;
import io.github.empty7k.alocahub.usecase.instituicao.AtualizarInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ConsultarImportacaoInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ConsultarInstituicaoPorIdUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.CriarInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ExcluirInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ImportarInstituicoesCsvAssincronoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ImportarInstituicoesCsvUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ListarErrosImportacaoInstituicaoUseCase;
import io.github.empty7k.alocahub.usecase.instituicao.ListarInstituicoesUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InstituicaoController.class)
@Import(SecurityConfig.class)
class InstituicaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CriarInstituicaoUseCase criarInstituicaoUseCase;
    @MockitoBean
    private ConsultarInstituicaoPorIdUseCase consultarInstituicaoPorIdUseCase;
    @MockitoBean
    private ListarInstituicoesUseCase listarInstituicoesUseCase;
    @MockitoBean
    private AtualizarInstituicaoUseCase atualizarInstituicaoUseCase;
    @MockitoBean
    private ExcluirInstituicaoUseCase excluirInstituicaoUseCase;
    @MockitoBean
    private ImportarInstituicoesCsvUseCase importarInstituicoesCsvUseCase;
    @MockitoBean
    private ImportarInstituicoesCsvAssincronoUseCase importarInstituicoesCsvAssincronoUseCase;
    @MockitoBean
    private ConsultarImportacaoInstituicaoUseCase consultarImportacaoInstituicaoUseCase;
    @MockitoBean
    private ListarErrosImportacaoInstituicaoUseCase listarErrosImportacaoInstituicaoUseCase;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void deveExecutarCrudCompletoDeInstituicao() throws Exception {
        InstituicaoRequestDTO request = new InstituicaoRequestDTO("USP", "São Paulo", "SP");
        InstituicaoResponseDTO response = new InstituicaoResponseDTO(1, "USP", "São Paulo", "SP");

        when(criarInstituicaoUseCase.executar(request)).thenReturn(new CadastroResponseDTO(1));
        when(consultarInstituicaoPorIdUseCase.executar(1)).thenReturn(response);
        when(listarInstituicoesUseCase.executar(eq(null), any()))
                .thenReturn(new PageImpl<>(List.of(response), PageRequest.of(0, 10), 1));
        when(atualizarInstituicaoUseCase.executar(1, request)).thenReturn(response);
        doNothing().when(excluirInstituicaoUseCase).executar(1);

        mockMvc.perform(post("/instituicoes")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/instituicoes/1")))
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/instituicoes/1").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uf").value("SP"));

        mockMvc.perform(get("/instituicoes").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome").value("USP"))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        mockMvc.perform(put("/instituicoes/1")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cidade").value("São Paulo"));

        mockMvc.perform(delete("/instituicoes/1").with(admin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void deveRejeitarMultiplosCamposInvalidosEUfInvalida() throws Exception {
        mockMvc.perform(post("/instituicoes")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"cidade\":\"\",\"uf\":\"ZZ\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors", hasSize(3)));
    }

    @Test
    void deveRetornar404E409EmProblemDetail() throws Exception {
        InstituicaoRequestDTO request = new InstituicaoRequestDTO("USP", "São Paulo", "SP");
        when(criarInstituicaoUseCase.executar(request))
                .thenThrow(new RecursoJaExisteException("Instituição de ensino já existente."));
        when(consultarInstituicaoPorIdUseCase.executar(99))
                .thenThrow(new RecursoNaoEncontradoException("Instituição de ensino não encontrada."));

        mockMvc.perform(post("/instituicoes")
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/instituicoes/99").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void deveImportarCsvConsultarImportacaoEListarErros() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 12, 21, 11, 30);
        ImportacaoInstituicaoResponseDTO importacao = new ImportacaoInstituicaoResponseDTO(
                7, "lote.csv", StatusImportacao.CONCLUIDA, now, now, now, 2, 1, 1);
        MockMultipartFile file = new MockMultipartFile(
                "arquivo", "lote.csv", "text/csv", "nome,cidade,uf\nUSP,SP,SP".getBytes(StandardCharsets.UTF_8));

        when(importarInstituicoesCsvUseCase.executar(any())).thenReturn(importacao);
        when(consultarImportacaoInstituicaoUseCase.executar(7)).thenReturn(importacao);
        when(listarErrosImportacaoInstituicaoUseCase.executar(eq(7), any()))
                .thenReturn(new PageImpl<>(
                        List.of(new ErroImportacaoInstituicaoResponseDTO(1, 2, "UF inválida")),
                        PageRequest.of(0, 10),
                        1));

        mockMvc.perform(multipart("/instituicoes/importacoes").file(file).with(admin()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/instituicoes/importacoes/7")))
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.totalSucesso").value(1));

        mockMvc.perform(get("/instituicoes/importacoes/7").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));

        mockMvc.perform(get("/instituicoes/importacoes/7/erros").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].numeroLinha").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        ImportacaoInstituicaoResponseDTO pendente = new ImportacaoInstituicaoResponseDTO(
                8, "lote.csv", StatusImportacao.PENDENTE, now, null, null, 0, 0, 0);
        when(importarInstituicoesCsvAssincronoUseCase.executar(any())).thenReturn(pendente);

        mockMvc.perform(multipart("/instituicoes/importacoes/assincrona").file(file).with(admin()))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", endsWith("/instituicoes/importacoes/8")))
                .andExpect(jsonPath("$.status").value("PENDENTE"));
    }
}
