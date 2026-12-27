package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiReindexacaoResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.CargoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.EmpresaEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.TrilhaEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.enums.Senioridade;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.enums.StatusColaborador;
import io.github.empty7k.alocahub.enums.StatusVaga;
import io.github.empty7k.alocahub.exception.ServicoIndisponivelException;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import io.github.empty7k.alocahub.service.AuditoriaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiIndexacaoServiceTest {

    @Mock private ObjectProvider<VectorStore> vectorStoreProvider;
    @Mock private VectorStore vectorStore;
    @Mock private ColaboradorRepository colaboradorRepository;
    @Mock private CandidatoRepository candidatoRepository;
    @Mock private VagaRepository vagaRepository;
    @Mock private AlocacaoRepository alocacaoRepository;
    @Mock private AuditoriaService auditoriaService;

    @InjectMocks
    private AiIndexacaoService service;

    @Test
    void deveGerarIdDeterministicoEMinimizarDadosPessoaisLgpd() {
        UUID colabId = UUID.randomUUID();
        UUID candId = UUID.randomUUID();

        ColaboradorEntity colab = ColaboradorEntity.builder()
                .id(colabId)
                .nome("Ana Beatriz")
                .emailCorporativo("ana.segredo@empresa.com")
                .telefone("11999990000")
                .cargo(CargoEntity.builder().id(1).nome("Tech Lead").build())
                .trilha(TrilhaEntity.builder().id(2).nome("Backend").build())
                .senioridade(Senioridade.SENIOR)
                .status(StatusColaborador.ALOCADO)
                .dataAdmissao(LocalDate.of(2025, 1, 10))
                .linguagens(Set.of(LinguagemEntity.builder().id(4).nome("Java").build()))
                .build();

        CandidatoEntity cand = CandidatoEntity.builder()
                .id(candId)
                .nome("Bruno Souza")
                .email("bruno.pessoal@email.com")
                .telefone("31988887777")
                .linkedinUrl("https://linkedin.com/in/bruno-privado")
                .senioridade(Senioridade.PLENO)
                .status(StatusCandidato.ENTREVISTA)
                .linguagens(Set.of(LinguagemEntity.builder().id(10).nome("Python").build()))
                .build();

        Document docColab1 = service.construirDocumentoColaborador(colab, 60);
        Document docColab2 = service.construirDocumentoColaborador(colab, 60);
        assertThat(docColab1.getId()).isEqualTo(docColab2.getId());
        assertThat(docColab1.getText())
                .contains("Ana Beatriz")
                .contains("Parcialmente alocado (60%, 40% livre)")
                .doesNotContain("ana.segredo@empresa.com")
                .doesNotContain("11999990000");
        assertThat(docColab1.getMetadata())
                .containsEntry("tipo", "COLABORADOR")
                .containsEntry("visibilidade", "INTERNO")
                .containsEntry("ocupacaoPercentual", 60);

        Document docCand = service.construirDocumentoCandidato(cand);
        assertThat(docCand.getText())
                .contains("Bruno Souza")
                .doesNotContain("bruno.pessoal@email.com")
                .doesNotContain("31988887777")
                .doesNotContain("linkedin.com/in/bruno-privado");
        assertThat(docCand.getMetadata())
                .containsEntry("tipo", "CANDIDATO")
                .containsEntry("visibilidade", "RECRUTAMENTO");
    }

    @Test
    @SuppressWarnings("unchecked")
    void deveReindexarTodasAsEntidadesDeFormaIdempotente() {
        UUID colabId = UUID.randomUUID();
        UUID candId = UUID.randomUUID();
        UUID vagaId = UUID.randomUUID();

        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        when(colaboradorRepository.findAll()).thenReturn(List.of(
                ColaboradorEntity.builder()
                        .id(colabId).nome("Gabriel").senioridade(Senioridade.SENIOR)
                        .status(StatusColaborador.DISPONIVEL).dataAdmissao(LocalDate.of(2025, 2, 1))
                        .cargo(CargoEntity.builder().nome("Dev").build()).build()
        ));
        when(alocacaoRepository.somarDedicacaoAtivaPorColaboradores(List.of(colabId))).thenReturn(List.of());
        when(candidatoRepository.findAll()).thenReturn(List.of(
                CandidatoEntity.builder()
                        .id(candId).nome("Camila").senioridade(Senioridade.PLENO)
                        .status(StatusCandidato.APROVADO).build()
        ));
        when(vagaRepository.findAll()).thenReturn(List.of(
                VagaEntity.builder()
                        .id(vagaId).titulo("Java Sênior").senioridade(Senioridade.SENIOR)
                        .status(StatusVaga.ABERTA).quantidadePosicoes(1)
                        .empresa(EmpresaEntity.builder().nomeFantasia("Vertex").build())
                        .cargo(CargoEntity.builder().nome("Dev").build()).build()
        ));

        AiReindexacaoResponseDTO res = service.reindexarTudo();

        assertThat(res.colaboradoresIndexados()).isEqualTo(1);
        assertThat(res.candidatosIndexados()).isEqualTo(1);
        assertThat(res.vagasIndexadas()).isEqualTo(1);
        assertThat(res.totalDocumentos()).isEqualTo(3);

        verify(vectorStore).delete(anyList());
        ArgumentCaptor<List<Document>> captor = ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(captor.capture());
        assertThat(captor.getValue()).hasSize(3);
        verify(auditoriaService).registrar(
                eq(AcaoAuditoria.REINDEXAR_IA), eq("AI_VECTOR_STORE"), eq("full"), contains("total=3"));
    }

    @Test
    void deveRemoverDocumentoELancar503QuandoVectorStoreAusente() {
        UUID id = UUID.randomUUID();
        when(vectorStoreProvider.getIfAvailable()).thenReturn(vectorStore);
        service.remover(TipoDocumentoAi.VAGA, id);
        verify(vectorStore).delete(List.of(AiIndexacaoService.gerarDocumentId(TipoDocumentoAi.VAGA, id)));

        when(vectorStoreProvider.getIfAvailable()).thenReturn(null);
        assertThatThrownBy(() -> service.reindexarTudo())
                .isInstanceOf(ServicoIndisponivelException.class);
    }
}
