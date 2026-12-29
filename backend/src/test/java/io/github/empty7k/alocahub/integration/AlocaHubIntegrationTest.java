package io.github.empty7k.alocahub.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AlocaHubIntegrationTest.DeterministicEmbeddingConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class AlocaHubIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@alocahub.local";
    private static final String ADMIN_PASSWORD = "AdminTestPassword123!";
    private static final int VECTOR_DIMENSIONS = 768;

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(
            DockerImageName.parse("pgvector/pgvector:pg18").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("alocahub_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("security.bootstrap.admin-email", () -> ADMIN_EMAIL);
        registry.add("security.bootstrap.admin-password", () -> ADMIN_PASSWORD);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VectorStore vectorStore;

    private String bearerToken;

    @BeforeEach
    void autenticarAdmin() throws Exception {
        if (bearerToken != null) {
            return;
        }
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN_EMAIL + "\",\"senha\":\"" + ADMIN_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        bearerToken = "Bearer " + objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asString();
    }

    @Test
    void deveExigirAutenticacaoEmRotasProtegidas() throws Exception {
        mockMvc.perform(get("/cargos"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void deveAplicarMigrationsECargasIniciaisLiquibase() throws Exception {
        mockMvc.perform(get("/trilhas").header("Authorization", bearerToken).param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(11))
                .andExpect(jsonPath("$.content[*].nome", hasItem("Backend")));

        mockMvc.perform(get("/linguagens").header("Authorization", bearerToken).param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(14))
                .andExpect(jsonPath("$.content[*].nome", hasItem("Java")));
    }

    @Test
    void devePermitirRecriacaoAposSoftDeleteEBloquearDuplicidadeCaseInsensitive() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/cargos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Engenheiro QA Integracao\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        int id = created.get("id").asInt();

        mockMvc.perform(post("/cargos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"engenheiro qa integracao\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(delete("/cargos/{id}", id).header("Authorization", bearerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/cargos/{id}", id).header("Authorization", bearerToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/cargos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Engenheiro QA Integracao\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void deveExecutarCrudComFiltroPorNomeEmCursosTrilhasEInstituicoes() throws Exception {
        MvcResult cursoResult = mockMvc.perform(post("/cursos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Curso Integracao Test\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int cursoId = objectMapper.readTree(cursoResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/cursos").header("Authorization", bearerToken).param("nome", "integracao test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(cursoId)));

        mockMvc.perform(put("/cursos/{id}", cursoId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Curso Integracao Atualizado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Curso Integracao Atualizado"));

        mockMvc.perform(delete("/cursos/{id}", cursoId).header("Authorization", bearerToken))
                .andExpect(status().isNoContent());

        MvcResult trilhaResult = mockMvc.perform(post("/trilhas")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"TrilhaIT\",\"descricao\":\"Trilha de Integracao\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int trilhaId = objectMapper.readTree(trilhaResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/trilhas").header("Authorization", bearerToken).param("nome", "trilhait"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(trilhaId)));

        mockMvc.perform(put("/trilhas/{id}", trilhaId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"TrilhaIT2\",\"descricao\":\"Trilha Atualizada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("TrilhaIT2"));

        mockMvc.perform(delete("/trilhas/{id}", trilhaId).header("Authorization", bearerToken))
                .andExpect(status().isNoContent());

        MvcResult instResult = mockMvc.perform(post("/instituicoes")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Instituicao Integracao\",\"cidade\":\"Curitiba\",\"uf\":\"PR\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int instId = objectMapper.readTree(instResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(post("/instituicoes")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"instituicao integracao\",\"cidade\":\"curitiba\",\"uf\":\"pr\"}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(post("/instituicoes")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Invalida\",\"cidade\":\"Cidade\",\"uf\":\"ZZ\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors", hasSize(1)));

        mockMvc.perform(get("/instituicoes").header("Authorization", bearerToken).param("nome", "integracao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(instId)));

        mockMvc.perform(put("/instituicoes/{id}", instId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Instituicao Atualizada\",\"cidade\":\"Curitiba\",\"uf\":\"PR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Instituicao Atualizada"));

        mockMvc.perform(delete("/instituicoes/{id}", instId).header("Authorization", bearerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void deveImportarCsvDeInstituicoesComSucessoEErrosPersistidos() throws Exception {
        String csv = "nome,cidade,uf\n"
                + "Universidade Alfa CSV,Recife,PE\n"
                + "Instituto Beta CSV,Salvador,BA\n"
                + "universidade alfa csv,recife,pe\n"
                + "UF Invalida,Fortaleza,ZZ\n"
                + "=CMD(),Rio de Janeiro,RJ\n";

        MockMultipartFile file = new MockMultipartFile(
                "arquivo", "lote-it.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        MvcResult importResult = mockMvc.perform(multipart("/instituicoes/importacoes")
                        .file(file)
                        .header("Authorization", bearerToken))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.totalLinhas").value(5))
                .andExpect(jsonPath("$.totalSucesso").value(2))
                .andExpect(jsonPath("$.totalErros").value(3))
                .andReturn();

        int importacaoId = objectMapper.readTree(importResult.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(get("/instituicoes/importacoes/{id}", importacaoId).header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.totalSucesso").value(2))
                .andExpect(jsonPath("$.totalErros").value(3));

        mockMvc.perform(get("/instituicoes/importacoes/{id}/erros", importacaoId).header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].numeroLinha").value(4))
                .andExpect(jsonPath("$.content[1].numeroLinha").value(5))
                .andExpect(jsonPath("$.content[2].numeroLinha").value(6));

        mockMvc.perform(get("/instituicoes").header("Authorization", bearerToken).param("nome", "Alfa CSV"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].nome", hasItem("Universidade Alfa CSV")));
    }

    @Test
    void deveExporActuatorHealthESegurancaBasicaEOpenApiDocs() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-Id"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());

        mockMvc.perform(get("/actuator/health").header("X-Correlation-Id", "it-trace-001"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-Id", "it-trace-001"));

        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("AlocaHub API"));

        mockMvc.perform(get("/actuator/metrics"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator/metrics").header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.names").isArray());

        mockMvc.perform(get("/actuator/env").header("Authorization", bearerToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("AlocaHub API"))
                .andExpect(jsonPath("$.paths", hasKey("/auth/login")))
                .andExpect(jsonPath("$.paths", hasKey("/cargos")))
                .andExpect(jsonPath("$.paths", hasKey("/cursos")))
                .andExpect(jsonPath("$.paths", hasKey("/instituicoes")))
                .andExpect(jsonPath("$.paths", hasKey("/instituicoes/importacoes")))
                .andExpect(jsonPath("$.paths", hasKey("/linguagens")))
                .andExpect(jsonPath("$.paths", hasKey("/trilhas")))
                .andExpect(jsonPath("$.paths", hasKey("/empresas")))
                .andExpect(jsonPath("$.paths", hasKey("/candidatos")))
                .andExpect(jsonPath("$.paths", hasKey("/colaboradores")))
                .andExpect(jsonPath("$.paths", hasKey("/alocacoes")));
    }

    @Test
    void deveExecutarFluxoCompletoDoCoreDoAlocaHub() throws Exception {
        // 1. Cargo
        MvcResult cargoRes = mockMvc.perform(post("/cargos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Engenheiro de Software IT\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int cargoId = objectMapper.readTree(cargoRes.getResponse().getContentAsString()).get("id").asInt();

        // 2. Empresa
        MvcResult empresaRes = mockMvc.perform(post("/empresas")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Acme Tecnologia LTDA",
                                  "nomeFantasia": "Acme Tech",
                                  "cnpj": "11.222.333/0001-81",
                                  "emailContato": "contato@acmetech.example",
                                  "cidade": "São Paulo",
                                  "uf": "SP"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String empresaId = objectMapper.readTree(empresaRes.getResponse().getContentAsString()).get("id").asString();

        // 3. Candidato
        MvcResult candidatoRes = mockMvc.perform(post("/candidatos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Mariana Costa",
                                  "email": "mariana.it@example.com",
                                  "senioridade": "SENIOR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String candidatoId = objectMapper.readTree(candidatoRes.getResponse().getContentAsString()).get("id").asString();

        // 4. Colaborador (vinculado ao candidato -> candidato vira CONTRATADO)
        MvcResult colabRes = mockMvc.perform(post("/colaboradores")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Mariana Costa",
                                  "emailCorporativo": "mariana.costa@alocahub.example",
                                  "cargoId": %d,
                                  "candidatoOrigemId": "%s",
                                  "senioridade": "SENIOR",
                                  "dataAdmissao": "2026-12-01"
                                }
                                """.formatted(cargoId, candidatoId)))
                .andExpect(status().isCreated())
                .andReturn();
        String colabId = objectMapper.readTree(colabRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(get("/candidatos/{id}", candidatoId).header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONTRATADO"));

        // 5. Alocação (100% -> colaborador vira ALOCADO)
        MvcResult alocRes = mockMvc.perform(post("/alocacoes")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "colaboradorId": "%s",
                                  "empresaId": "%s",
                                  "projeto": "Modernização Core",
                                  "funcao": "Tech Lead",
                                  "percentualDedicacao": 100,
                                  "dataInicio": "2026-12-05"
                                }
                                """.formatted(colabId, empresaId)))
                .andExpect(status().isCreated())
                .andReturn();
        String alocId = objectMapper.readTree(alocRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(get("/colaboradores/{id}", colabId).header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ALOCADO"));

        // 6. Tentar alocar mais 10% -> 409 Conflict
        mockMvc.perform(post("/alocacoes")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "colaboradorId": "%s",
                                  "empresaId": "%s",
                                  "projeto": "Projeto Extra",
                                  "funcao": "Consultora",
                                  "percentualDedicacao": 10,
                                  "dataInicio": "2026-12-10"
                                }
                                """.formatted(colabId, empresaId)))
                .andExpect(status().isConflict());

        // 7. Encerrar alocação -> colaborador volta para DISPONIVEL
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/alocacoes/{id}/encerrar", alocId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataFimReal\":\"2026-12-20\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENCERRADA"));

        mockMvc.perform(get("/colaboradores/{id}", colabId).header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISPONIVEL"));
    }

    @Test
    void deveExecutarFluxoDeRefreshLogoutUsuariosEAuditoriaLgpd() throws Exception {
        // 1. Login retorna accessToken e refreshToken
        MvcResult loginRes = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN_EMAIL + "\",\"senha\":\"" + ADMIN_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();
        String rt1 = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("refreshToken").asString();

        // 2. Rotacionar refreshToken -> rt2
        MvcResult refreshRes = mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + rt1 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();
        String rt2 = objectMapper.readTree(refreshRes.getResponse().getContentAsString()).get("refreshToken").asString();

        // 3. Reusar rt1 já revogado -> 401
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + rt1 + "\"}"))
                .andExpect(status().isUnauthorized());

        // 4. Novo login + logout
        MvcResult login2 = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN_EMAIL + "\",\"senha\":\"" + ADMIN_PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String rt3 = objectMapper.readTree(login2.getResponse().getContentAsString()).get("refreshToken").asString();

        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + rt3 + "\"}"))
                .andExpect(status().isNoContent());

        // 5. Gestão de usuários (criar, listar, atualizar, excluir)
        MvcResult userRes = mockMvc.perform(post("/auth/usuarios")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Usuario Etapa5",
                                  "email": "etapa5@alocahub.local",
                                  "senha": "SenhaEtapa5!",
                                  "perfil": "RECRUTADOR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String userId = objectMapper.readTree(userRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(get("/auth/usuarios").header("Authorization", bearerToken).param("nome", "Etapa5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem(userId)));

        mockMvc.perform(put("/auth/usuarios/{id}", userId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Usuario Etapa5 Atualizado",
                                  "email": "etapa5@alocahub.local",
                                  "perfil": "GESTOR",
                                  "ativo": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("GESTOR"));

        mockMvc.perform(delete("/auth/usuarios/{id}", userId).header("Authorization", bearerToken))
                .andExpect(status().isNoContent());

        // 6. Trilha de auditoria LGPD registrada e acessível apenas para ADMIN
        mockMvc.perform(get("/auditoria").header("Authorization", bearerToken).param("recurso", "AUTH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").isNumber());
    }

    @Test
    void deveExecutarFluxoDeVagasMatchingECandidaturas() throws Exception {
        MvcResult cargoRes = mockMvc.perform(post("/cargos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Arquiteto Etapa6 IT\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int cargoId = objectMapper.readTree(cargoRes.getResponse().getContentAsString()).get("id").asInt();

        MvcResult empRes = mockMvc.perform(post("/empresas")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Beta Software LTDA",
                                  "nomeFantasia": "Beta Soft",
                                  "cnpj": "19131243000197",
                                  "emailContato": "rh@betasoft.example",
                                  "cidade": "Belo Horizonte",
                                  "uf": "MG"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String empId = objectMapper.readTree(empRes.getResponse().getContentAsString()).get("id").asString();

        MvcResult vagaRes = mockMvc.perform(post("/vagas")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "empresaId": "%s",
                                  "cargoId": %d,
                                  "trilhaId": 2,
                                  "titulo": "Arquiteto Java Etapa6",
                                  "senioridade": "SENIOR",
                                  "linguagemIds": [4]
                                }
                                """.formatted(empId, cargoId)))
                .andExpect(status().isCreated())
                .andReturn();
        String vagaId = objectMapper.readTree(vagaRes.getResponse().getContentAsString()).get("id").asString();

        MvcResult candRes = mockMvc.perform(post("/candidatos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Lucas Etapa6",
                                  "email": "lucas.etapa6@example.com",
                                  "senioridade": "SENIOR",
                                  "trilhaId": 2,
                                  "linguagemIds": [4]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String candId = objectMapper.readTree(candRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(get("/vagas/{id}/matching", vagaId).header("Authorization", bearerToken).param("minScore", "80"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidatos[*].id", hasItem(candId)));

        MvcResult candidaturaRes = mockMvc.perform(post("/candidaturas")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vagaId\":\"" + vagaId + "\",\"candidatoId\":\"" + candId + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        String candidaturaId = objectMapper.readTree(candidaturaRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(get("/vagas/{id}", vagaId).header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/candidaturas/{id}/etapa", candidaturaId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"etapa\":\"APROVADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.etapa").value("APROVADO"));

        mockMvc.perform(get("/candidatos/{id}", candId).header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/vagas/{id}/fechar", vagaId)
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FECHADA"));
    }

    @Test
    void deveRetornarDashboardResumoEProcessarCsvAssincrono() throws Exception {
        mockMvc.perform(get("/dashboard/resumo").header("Authorization", bearerToken).param("diasAviso", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taxaOcupacaoPercentual").isNumber())
                .andExpect(jsonPath("$.alocacoesProximasVencimento").isArray());

        String csv = "nome,cidade,uf\nUniversidade Async IT,Florianópolis,SC\n";
        MockMultipartFile file = new MockMultipartFile(
                "arquivo", "async-it.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        MvcResult asyncRes = mockMvc.perform(multipart("/instituicoes/importacoes/assincrona")
                        .file(file)
                        .header("Authorization", bearerToken))
                .andExpect(status().isAccepted())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn();

        int importacaoId = objectMapper.readTree(asyncRes.getResponse().getContentAsString()).get("id").asInt();

        String statusFinal = "PENDENTE";
        for (int i = 0; i < 25; i++) {
            MvcResult poll = mockMvc.perform(get("/instituicoes/importacoes/{id}", importacaoId)
                            .header("Authorization", bearerToken))
                    .andExpect(status().isOk())
                    .andReturn();
            statusFinal = objectMapper.readTree(poll.getResponse().getContentAsString()).get("status").asString();
            if ("CONCLUIDA".equals(statusFinal) || "FALHA".equals(statusFinal)) {
                break;
            }
            Thread.sleep(200);
        }
        org.assertj.core.api.Assertions.assertThat(statusFinal).isEqualTo("CONCLUIDA");
    }

    @Test
    void devePersistirERecuperarDocumentosNoPgVectorStore() {
        String idJava = UUID.randomUUID().toString();
        String idPython = UUID.randomUUID().toString();

        Document docJava = new Document(
                idJava,
                "Consultora sênior Java 21 Spring Boot PostgreSQL",
                Map.of("tipo", "COLABORADOR", "stack", "java", "status", "DISPONIVEL")
        );
        Document docPython = new Document(
                idPython,
                "Engenheiro pleno Python ETL Spark Airflow",
                Map.of("tipo", "COLABORADOR", "stack", "python", "status", "ALOCADO")
        );

        vectorStore.add(List.of(docJava, docPython));

        List<Document> resultados = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query("Java 21 Spring Boot")
                        .topK(2)
                        .filterExpression("stack == 'java' && status == 'DISPONIVEL'")
                        .build()
        );

        assertThat(resultados)
                .isNotEmpty()
                .extracting(Document::getId)
                .contains(idJava)
                .doesNotContain(idPython);
    }

    @Test
    void deveIndexarEResponderViaRagComFontesERecusarForaDoDominio() throws Exception {
        // Cria registros próprios para não depender da ordem de execução dos demais testes
        MvcResult cargoRes = mockMvc.perform(post("/cargos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Especialista Java RAG IT\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int cargoId = objectMapper.readTree(cargoRes.getResponse().getContentAsString()).get("id").asInt();

        mockMvc.perform(post("/colaboradores")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Elena Java RAG",
                                  "emailCorporativo": "elena.rag@alocahub.local",
                                  "cargoId": %d,
                                  "trilhaId": 2,
                                  "senioridade": "SENIOR",
                                  "dataAdmissao": "2026-01-10",
                                  "linguagemIds": [4]
                                }
                                """.formatted(cargoId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/ai/reindexar")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDocumentos").isNumber());

        // Pergunta aderente ao domínio (encontra documentos com vetor Java/Spring)
        mockMvc.perform(post("/api/ai/ask")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"Quem tem experiência em Java e Spring?\",\"topK\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundamentada").value(true))
                .andExpect(jsonPath("$.fontes").isNotEmpty())
                .andExpect(jsonPath("$.tokensTotal").value(60));

        // Pergunta totalmente fora do domínio (threshold > similaridade -> contexto vazio -> recusa segura)
        mockMvc.perform(post("/api/ai/ask")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"Receita de bolo de cenoura com cobertura de chocolate\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundamentada").value(false))
                .andExpect(jsonPath("$.fontes").isEmpty());

        mockMvc.perform(get("/auditoria").header("Authorization", bearerToken).param("recurso", "AI_RAG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").isNumber());
    }

    @Test
    void deveExecutarToolCallingComRbacViaToolContextELimiteDeChamadas() throws Exception {
        // 1. Dados próprios (teste 100% autocontido)
        MvcResult cargoRes = mockMvc.perform(post("/cargos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Especialista Java Tool IT\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int cargoId = objectMapper.readTree(cargoRes.getResponse().getContentAsString()).get("id").asInt();

        MvcResult empRes = mockMvc.perform(post("/empresas")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Gamma Tool Calling LTDA",
                                  "nomeFantasia": "Gamma Tool",
                                  "cnpj": "45723174000110",
                                  "emailContato": "contato@gammatool.example",
                                  "cidade": "Curitiba",
                                  "uf": "PR"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String empresaId = objectMapper.readTree(empRes.getResponse().getContentAsString()).get("id").asString();

        MvcResult colabRes = mockMvc.perform(post("/colaboradores")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Henrique Java Tool",
                                  "emailCorporativo": "henrique.tool@alocahub.local",
                                  "cargoId": %d,
                                  "trilhaId": 2,
                                  "senioridade": "SENIOR",
                                  "dataAdmissao": "2026-01-15",
                                  "linguagemIds": [4]
                                }
                                """.formatted(cargoId)))
                .andExpect(status().isCreated())
                .andReturn();
        String colabId = objectMapper.readTree(colabRes.getResponse().getContentAsString()).get("id").asString();

        DeterministicEmbeddingConfig.toolColaboradorId = colabId;
        DeterministicEmbeddingConfig.toolEmpresaId = empresaId;

        mockMvc.perform(post("/api/ai/reindexar")
                        .header("Authorization", bearerToken))
                .andExpect(status().isOk());

        // 2. Cria usuário VISUALIZADOR para validar bloqueio RBAC via ToolContext
        mockMvc.perform(post("/auth/usuarios")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Visualizador Tool IT",
                                  "email": "visualizador.tool@alocahub.local",
                                  "senha": "ViewerTestPassword123!",
                                  "perfil": "VISUALIZADOR"
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult viewerLogin = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"visualizador.tool@alocahub.local\",\"senha\":\"ViewerTestPassword123!\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String viewerToken = "Bearer " + objectMapper.readTree(viewerLogin.getResponse().getContentAsString())
                .get("accessToken").asString();

        // 3. Execução de ferramenta somente leitura (consultarDisponibilidadeColaborador)
        mockMvc.perform(post("/api/ai/ask")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"Java DISPONIBILIDADE_TOOL_IT disponibilidade\",\"topK\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fundamentada").value(true))
                .andExpect(jsonPath("$.ferramentasAcionadas", hasItem("consultarDisponibilidadeColaborador")));

        // 4. Bloqueio RBAC via ToolContext: VISUALIZADOR não pode simular alocação
        mockMvc.perform(post("/api/ai/ask")
                        .header("Authorization", viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"Java SIMULAR_BLOQUEIO_TOOL_IT\",\"topK\":3}"))
                .andExpect(status().isForbidden());

        // 5. ADMIN simula alocação via Tool Calling (sem gravar no banco!)
        mockMvc.perform(post("/api/ai/ask")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"Java SIMULAR_BLOQUEIO_TOOL_IT\",\"topK\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ferramentasAcionadas", hasItem("simularAlocacao")))
                .andExpect(jsonPath("$.simulacoes[0].viavel").value(true))
                .andExpect(jsonPath("$.simulacoes[0].requerConfirmacaoManual").value(true))
                .andExpect(jsonPath("$.simulacoes[0].efetivada").value(false));

        mockMvc.perform(get("/alocacoes")
                        .header("Authorization", bearerToken)
                        .param("colaboradorId", colabId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));

        // 6. Limite máximo de tool calls interrompe loop infinito com 429
        mockMvc.perform(post("/api/ai/ask")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pergunta\":\"Java LOOP_LIMITE_TOOL_IT\",\"topK\":3}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.title").value("Limite de ferramentas excedido"));

        // 7. Auditoria de execução das ferramentas
        mockMvc.perform(get("/auditoria")
                        .header("Authorization", bearerToken)
                        .param("acao", "EXECUTAR_FERRAMENTA_IA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").isNumber());
    }

    @Test
    void deveAtualizarCandidatoColaboradorEVagaMantendoEAlterandoLinguagensSemConflito() throws Exception {
        MvcResult langsRes = mockMvc.perform(get("/linguagens")
                        .header("Authorization", bearerToken)
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode langsContent = objectMapper.readTree(langsRes.getResponse().getContentAsString()).get("content");
        List<Integer> langIds = new ArrayList<>();
        for (JsonNode node : langsContent) {
            langIds.add(node.get("id").asInt());
        }
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        while (langIds.size() < 3) {
            MvcResult createdLang = mockMvc.perform(post("/linguagens")
                            .header("Authorization", bearerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\":\"Lang" + langIds.size() + suffix + "\"}"))
                    .andExpect(status().isCreated())
                    .andReturn();
            langIds.add(objectMapper.readTree(createdLang.getResponse().getContentAsString()).get("id").asInt());
        }
        int lang1 = langIds.get(0);
        int lang2 = langIds.get(1);
        int lang3 = langIds.get(2);

        // Candidato: criar com [lang1, lang2], atualizar mantendo, trocar para [lang1, lang3] e limpar para []
        MvcResult candRes = mockMvc.perform(post("/candidatos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Candidato Skills %s",
                                  "email": "cand.skills.%s@example.com",
                                  "senioridade": "SENIOR",
                                  "linguagemIds": [%d, %d]
                                }
                                """.formatted(suffix, suffix, lang1, lang2)))
                .andExpect(status().isCreated())
                .andReturn();
        String candId = objectMapper.readTree(candRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(put("/candidatos/{id}", candId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Candidato Skills Editado %s",
                                  "email": "cand.skills.%s@example.com",
                                  "senioridade": "SENIOR",
                                  "observacoes": "Mesmas linguagens",
                                  "linguagemIds": [%d, %d]
                                }
                                """.formatted(suffix, suffix, lang1, lang2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Candidato Skills Editado " + suffix))
                .andExpect(jsonPath("$.linguagemIds", hasSize(2)));

        mockMvc.perform(put("/candidatos/{id}", candId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Candidato Skills Trocado %s",
                                  "email": "cand.skills.%s@example.com",
                                  "senioridade": "SENIOR",
                                  "linguagemIds": [%d, %d]
                                }
                                """.formatted(suffix, suffix, lang1, lang3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linguagemIds", hasSize(2)))
                .andExpect(jsonPath("$.linguagemIds", hasItem(lang1)))
                .andExpect(jsonPath("$.linguagemIds", hasItem(lang3)));

        mockMvc.perform(put("/candidatos/{id}", candId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Candidato Sem Skills %s",
                                  "email": "cand.skills.%s@example.com",
                                  "senioridade": "SENIOR",
                                  "linguagemIds": []
                                }
                                """.formatted(suffix, suffix)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linguagemIds", hasSize(0)));

        // Cargo e empresa para testar colaborador e vaga
        MvcResult cargoRes = mockMvc.perform(post("/cargos")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Cargo Skills " + suffix + "\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        int cargoId = objectMapper.readTree(cargoRes.getResponse().getContentAsString()).get("id").asInt();

        MvcResult empRes = mockMvc.perform(post("/empresas")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razaoSocial": "Skills Corp %s LTDA",
                                  "nomeFantasia": "Skills Corp %s",
                                  "cnpj": "12.345.678/0001-95",
                                  "emailContato": "skills.%s@example.com",
                                  "cidade": "São Paulo",
                                  "uf": "SP"
                                }
                                """.formatted(suffix, suffix, suffix)))
                .andExpect(status().isCreated())
                .andReturn();
        String empId = objectMapper.readTree(empRes.getResponse().getContentAsString()).get("id").asString();

        // Colaborador: criar e atualizar mantendo [lang1, lang2]
        MvcResult colabRes = mockMvc.perform(post("/colaboradores")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Colab Skills %s",
                                  "emailCorporativo": "colab.skills.%s@alocahub.example",
                                  "cargoId": %d,
                                  "senioridade": "PLENO",
                                  "dataAdmissao": "2026-12-01",
                                  "linguagemIds": [%d, %d]
                                }
                                """.formatted(suffix, suffix, cargoId, lang1, lang2)))
                .andExpect(status().isCreated())
                .andReturn();
        String colabId = objectMapper.readTree(colabRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(put("/colaboradores/{id}", colabId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Colab Skills Editado %s",
                                  "emailCorporativo": "colab.skills.%s@alocahub.example",
                                  "cargoId": %d,
                                  "senioridade": "PLENO",
                                  "dataAdmissao": "2026-12-01",
                                  "linguagemIds": [%d, %d]
                                }
                                """.formatted(suffix, suffix, cargoId, lang1, lang2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Colab Skills Editado " + suffix))
                .andExpect(jsonPath("$.linguagemIds", hasSize(2)));

        // Vaga: criar e atualizar mantendo [lang1, lang2]
        MvcResult vagaRes = mockMvc.perform(post("/vagas")
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "empresaId": "%s",
                                  "cargoId": %d,
                                  "titulo": "Vaga Skills %s",
                                  "senioridade": "SENIOR",
                                  "quantidadePosicoes": 1,
                                  "dataAbertura": "2026-12-01",
                                  "linguagemIds": [%d, %d]
                                }
                                """.formatted(empId, cargoId, suffix, lang1, lang2)))
                .andExpect(status().isCreated())
                .andReturn();
        String vagaId = objectMapper.readTree(vagaRes.getResponse().getContentAsString()).get("id").asString();

        mockMvc.perform(put("/vagas/{id}", vagaId)
                        .header("Authorization", bearerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "empresaId": "%s",
                                  "cargoId": %d,
                                  "titulo": "Vaga Skills Editada %s",
                                  "senioridade": "SENIOR",
                                  "quantidadePosicoes": 2,
                                  "dataAbertura": "2026-12-01",
                                  "linguagemIds": [%d, %d]
                                }
                                """.formatted(empId, cargoId, suffix, lang1, lang2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Vaga Skills Editada " + suffix))
                .andExpect(jsonPath("$.linguagemIds", hasSize(2)));
    }

    @TestConfiguration
    static class DeterministicEmbeddingConfig {

        static volatile String toolColaboradorId = "";
        static volatile String toolEmpresaId = "";
        private static final AtomicInteger LOOP_SEQ = new AtomicInteger();

        @Bean
        @Primary
        ChatModel deterministicChatModel() {
            return new ChatModel() {
                @Override
                public ChatResponse call(Prompt prompt) {
                    String content = prompt.getContents();
                    boolean temToolResponse = prompt.getInstructions().stream()
                            .anyMatch(m -> m instanceof ToolResponseMessage);

                    if (content.contains("LOOP_LIMITE_TOOL_IT")) {
                        String args = "{\"colaboradorId\":\"" + toolColaboradorId + "\"}";
                        AssistantMessage call = AssistantMessage.builder()
                                .content("")
                                .toolCalls(List.of(new AssistantMessage.ToolCall(
                                        "loop-" + LOOP_SEQ.incrementAndGet(),
                                        "function",
                                        "consultarDisponibilidadeColaborador",
                                        args)))
                                .build();
                        return new ChatResponse(List.of(new Generation(call)));
                    }

                    if (content.contains("SIMULAR_BLOQUEIO_TOOL_IT") && !temToolResponse) {
                        String args = "{\"colaboradorId\":\"" + toolColaboradorId
                                + "\",\"empresaId\":\"" + toolEmpresaId
                                + "\",\"projeto\":\"Projeto Simulado IT\""
                                + ",\"funcao\":\"Engenheiro Java\""
                                + ",\"percentualDedicacao\":40"
                                + ",\"dataInicio\":\"2026-06-01\""
                                + ",\"dataFimPrevista\":\"2026-08-31\"}";
                        AssistantMessage call = AssistantMessage.builder()
                                .content("")
                                .toolCalls(List.of(new AssistantMessage.ToolCall(
                                        "sim-1", "function", "simularAlocacao", args)))
                                .build();
                        return new ChatResponse(List.of(new Generation(call)));
                    }

                    if (content.contains("DISPONIBILIDADE_TOOL_IT") && !temToolResponse) {
                        String args = "{\"colaboradorId\":\"" + toolColaboradorId
                                + "\",\"dataInicio\":\"2026-06-01\""
                                + ",\"dataFim\":\"2026-06-30\"}";
                        AssistantMessage call = AssistantMessage.builder()
                                .content("")
                                .toolCalls(List.of(new AssistantMessage.ToolCall(
                                        "disp-1", "function", "consultarDisponibilidadeColaborador", args)))
                                .build();
                        return new ChatResponse(List.of(new Generation(call)));
                    }

                    boolean semContexto = content.contains("Não foram encontrados registros relevantes");
                    String reply = semContexto
                            ? "Não encontrei registros suficientes na base do AlocaHub para responder com segurança."
                            : "Com base nos registros recuperados do AlocaHub, encontrei perfis compatíveis.";
                    ChatResponseMetadata metadata = ChatResponseMetadata.builder()
                            .usage(new DefaultUsage(40, 20, 60))
                            .build();
                    return new ChatResponse(List.of(new Generation(new AssistantMessage(reply))), metadata);
                }

                @Override
                public ToolCallingChatOptions getOptions() {
                    return ToolCallingChatOptions.builder().build();
                }
            };
        }

        @Bean
        @Primary
        EmbeddingModel deterministicEmbeddingModel() {
            return new EmbeddingModel() {
                @Override
                public EmbeddingResponse call(EmbeddingRequest request) {
                    List<Embedding> embeddings = new ArrayList<>();
                    List<String> instructions = request.getInstructions();
                    for (int i = 0; i < instructions.size(); i++) {
                        embeddings.add(new Embedding(vetorizar(instructions.get(i)), i));
                    }
                    return new EmbeddingResponse(embeddings);
                }

                @Override
                public float[] embed(Document document) {
                    return vetorizar(document.getText() != null ? document.getText() : "");
                }

                @Override
                public int dimensions() {
                    return VECTOR_DIMENSIONS;
                }

                private float[] vetorizar(String texto) {
                    float[] vetor = new float[VECTOR_DIMENSIONS];
                    String normalizado = texto.toLowerCase();
                    if (normalizado.contains("java")) {
                        vetor[0] = 1.0f;
                    }
                    if (normalizado.contains("spring")) {
                        vetor[1] = 0.8f;
                    }
                    if (normalizado.contains("python")) {
                        vetor[2] = 1.0f;
                    }
                    if (normalizado.contains("etl") || normalizado.contains("spark")) {
                        vetor[3] = 0.8f;
                    }
                    if (normalizado.contains("bolo") || normalizado.contains("receita")) {
                        vetor[10] = 1.0f;
                    } else {
                        vetor[4] = 0.01f;
                    }
                    return vetor;
                }
            };
        }
    }
}
