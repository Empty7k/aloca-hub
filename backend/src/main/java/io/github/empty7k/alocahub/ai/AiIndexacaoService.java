package io.github.empty7k.alocahub.ai;

import io.github.empty7k.alocahub.dto.ai.AiReindexacaoResponseDTO;
import io.github.empty7k.alocahub.entity.CandidatoEntity;
import io.github.empty7k.alocahub.entity.ColaboradorEntity;
import io.github.empty7k.alocahub.entity.LinguagemEntity;
import io.github.empty7k.alocahub.entity.VagaEntity;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.exception.ServicoIndisponivelException;
import io.github.empty7k.alocahub.repository.AlocacaoRepository;
import io.github.empty7k.alocahub.repository.CandidatoRepository;
import io.github.empty7k.alocahub.repository.ColaboradorRepository;
import io.github.empty7k.alocahub.repository.VagaRepository;
import io.github.empty7k.alocahub.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiIndexacaoService {

    public static final String VISIBILIDADE_INTERNO = "INTERNO";
    public static final String VISIBILIDADE_RECRUTAMENTO = "RECRUTAMENTO";

    private final ObjectProvider<VectorStore> vectorStoreProvider;
    private final ColaboradorRepository colaboradorRepository;
    private final CandidatoRepository candidatoRepository;
    private final VagaRepository vagaRepository;
    private final AlocacaoRepository alocacaoRepository;
    private final AuditoriaService auditoriaService;

    public static String gerarDocumentId(TipoDocumentoAi tipo, UUID entidadeId) {
        String chave = tipo.name() + ":" + entidadeId;
        return UUID.nameUUIDFromBytes(chave.getBytes(StandardCharsets.UTF_8)).toString();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void indexarColaborador(UUID id) {
        VectorStore vectorStore = vectorStoreProvider.getIfAvailable();
        if (vectorStore == null) {
            return;
        }
        colaboradorRepository.findById(id).ifPresent(colaborador -> {
            int ocupacao = buscarOcupacoesAtivas(List.of(id)).getOrDefault(id, 0);
            Document doc = construirDocumentoColaborador(colaborador, ocupacao);
            substituirDocumento(vectorStore, doc);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void indexarCandidato(UUID id) {
        VectorStore vectorStore = vectorStoreProvider.getIfAvailable();
        if (vectorStore == null) {
            return;
        }
        candidatoRepository.findById(id).ifPresent(candidato -> {
            Document doc = construirDocumentoCandidato(candidato);
            substituirDocumento(vectorStore, doc);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void indexarVaga(UUID id) {
        VectorStore vectorStore = vectorStoreProvider.getIfAvailable();
        if (vectorStore == null) {
            return;
        }
        vagaRepository.findById(id).ifPresent(vaga -> {
            Document doc = construirDocumentoVaga(vaga);
            substituirDocumento(vectorStore, doc);
        });
    }

    public void remover(TipoDocumentoAi tipo, UUID id) {
        VectorStore vectorStore = vectorStoreProvider.getIfAvailable();
        if (vectorStore == null) {
            return;
        }
        String docId = gerarDocumentId(tipo, id);
        vectorStore.delete(List.of(docId));
    }

    @Transactional
    public AiReindexacaoResponseDTO reindexarTudo() {
        VectorStore vectorStore = vectorStoreProvider.getIfAvailable();
        if (vectorStore == null) {
            throw new ServicoIndisponivelException(
                    "Repositório vetorial (VectorStore) indisponível neste ambiente.");
        }

        long inicio = System.currentTimeMillis();

        List<ColaboradorEntity> colaboradores = colaboradorRepository.findAll();
        List<UUID> colaboradorIds = colaboradores.stream().map(ColaboradorEntity::getId).toList();
        Map<UUID, Integer> ocupacoes = buscarOcupacoesAtivas(colaboradorIds);

        List<CandidatoEntity> candidatos = candidatoRepository.findAll();
        List<VagaEntity> vagas = vagaRepository.findAll();

        List<Document> documentos = new ArrayList<>();
        for (ColaboradorEntity colaborador : colaboradores) {
            documentos.add(construirDocumentoColaborador(
                    colaborador, ocupacoes.getOrDefault(colaborador.getId(), 0)));
        }
        for (CandidatoEntity candidato : candidatos) {
            documentos.add(construirDocumentoCandidato(candidato));
        }
        for (VagaEntity vaga : vagas) {
            documentos.add(construirDocumentoVaga(vaga));
        }

        if (!documentos.isEmpty()) {
            List<String> ids = documentos.stream().map(Document::getId).toList();
            vectorStore.delete(ids);
            vectorStore.add(documentos);
        }

        long duracaoMs = System.currentTimeMillis() - inicio;
        auditoriaService.registrar(
                AcaoAuditoria.REINDEXAR_IA,
                "AI_VECTOR_STORE",
                "full",
                "Reindexação vetorial concluída: total=" + documentos.size()
                        + " (colaboradores=" + colaboradores.size()
                        + ", candidatos=" + candidatos.size()
                        + ", vagas=" + vagas.size() + ")");

        return new AiReindexacaoResponseDTO(
                colaboradores.size(),
                candidatos.size(),
                vagas.size(),
                documentos.size(),
                duracaoMs
        );
    }

    Document construirDocumentoColaborador(ColaboradorEntity c, int ocupacaoAtual) {
        String linguagens = formatarLinguagens(c.getLinguagens());
        String trilha = c.getTrilha() != null ? c.getTrilha().getNome() : "Não informada";
        String cargo = c.getCargo() != null ? c.getCargo().getNome() : "Não informado";
        String disponibilidade = ocupacaoAtual >= 100
                ? "Totalmente alocado (100%)"
                : ocupacaoAtual > 0
                ? "Parcialmente alocado (" + ocupacaoAtual + "%, " + (100 - ocupacaoAtual) + "% livre)"
                : "Disponível no bench (0% alocado)";

        // Minimização LGPD: não indexar e-mail pessoal ou telefone
        String texto = String.format(
                "Tipo: Colaborador interno. ID: %s. Nome: %s. Cargo: %s. Senioridade: %s. Trilha: %s. "
                        + "Status: %s. Ocupação atual: %s. Tecnologias e linguagens: %s. Data de admissão: %s.",
                c.getId(),
                c.getNome(),
                cargo,
                c.getSenioridade().name(),
                trilha,
                c.getStatus().name(),
                disponibilidade,
                linguagens.isBlank() ? "não informadas" : linguagens,
                c.getDataAdmissao()
        );

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("tipo", TipoDocumentoAi.COLABORADOR.name());
        metadata.put("entidadeId", c.getId().toString());
        metadata.put("titulo", c.getNome());
        metadata.put("senioridade", c.getSenioridade().name());
        metadata.put("status", c.getStatus().name());
        metadata.put("trilha", trilha);
        metadata.put("linguagens", linguagens.toLowerCase(Locale.ROOT));
        metadata.put("ocupacaoPercentual", ocupacaoAtual);
        metadata.put("visibilidade", VISIBILIDADE_INTERNO);

        return new Document(gerarDocumentId(TipoDocumentoAi.COLABORADOR, c.getId()), texto, metadata);
    }

    Document construirDocumentoCandidato(CandidatoEntity c) {
        String linguagens = formatarLinguagens(c.getLinguagens());
        String trilha = c.getTrilha() != null ? c.getTrilha().getNome() : "Não informada";
        String curso = c.getCurso() != null ? c.getCurso().getNome() : "Não informado";
        String instituicao = c.getInstituicao() != null ? c.getInstituicao().getNome() : "Não informada";

        // Minimização LGPD: não indexar e-mail pessoal, telefone ou LinkedIn
        String texto = String.format(
                "Tipo: Candidato em processo seletivo. ID: %s. Nome: %s. Senioridade: %s. Trilha: %s. "
                        + "Status: %s. Formação: %s (%s). Tecnologias e linguagens: %s.",
                c.getId(),
                c.getNome(),
                c.getSenioridade().name(),
                trilha,
                c.getStatus().name(),
                curso,
                instituicao,
                linguagens.isBlank() ? "não informadas" : linguagens
        );

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("tipo", TipoDocumentoAi.CANDIDATO.name());
        metadata.put("entidadeId", c.getId().toString());
        metadata.put("titulo", c.getNome());
        metadata.put("senioridade", c.getSenioridade().name());
        metadata.put("status", c.getStatus().name());
        metadata.put("trilha", trilha);
        metadata.put("linguagens", linguagens.toLowerCase(Locale.ROOT));
        metadata.put("visibilidade", VISIBILIDADE_RECRUTAMENTO);

        return new Document(gerarDocumentId(TipoDocumentoAi.CANDIDATO, c.getId()), texto, metadata);
    }

    Document construirDocumentoVaga(VagaEntity v) {
        String linguagens = formatarLinguagens(v.getLinguagens());
        String trilha = v.getTrilha() != null ? v.getTrilha().getNome() : "Não informada";
        String cargo = v.getCargo() != null ? v.getCargo().getNome() : "Não informado";
        String empresa = v.getEmpresa() != null ? v.getEmpresa().getNomeFantasia() : "Não informada";
        String empresaId = v.getEmpresa() != null && v.getEmpresa().getId() != null
                ? v.getEmpresa().getId().toString()
                : "não informado";

        String texto = String.format(
                "Tipo: Vaga / Demanda de projeto. ID: %s. Título: %s. Cliente: %s (Empresa ID: %s). Cargo: %s. Senioridade exigida: %s. "
                        + "Trilha: %s. Status: %s. Posições: %d. Tecnologias exigidas: %s. Descrição: %s.",
                v.getId(),
                v.getTitulo(),
                empresa,
                empresaId,
                cargo,
                v.getSenioridade().name(),
                trilha,
                v.getStatus().name(),
                v.getQuantidadePosicoes(),
                linguagens.isBlank() ? "não especificadas" : linguagens,
                v.getDescricao() != null ? v.getDescricao() : "sem descrição adicional"
        );

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("tipo", TipoDocumentoAi.VAGA.name());
        metadata.put("entidadeId", v.getId().toString());
        metadata.put("titulo", v.getTitulo());
        metadata.put("senioridade", v.getSenioridade().name());
        metadata.put("status", v.getStatus().name());
        metadata.put("trilha", trilha);
        metadata.put("linguagens", linguagens.toLowerCase(Locale.ROOT));
        metadata.put("visibilidade", VISIBILIDADE_INTERNO);

        return new Document(gerarDocumentId(TipoDocumentoAi.VAGA, v.getId()), texto, metadata);
    }

    private void substituirDocumento(VectorStore vectorStore, Document doc) {
        vectorStore.delete(List.of(doc.getId()));
        vectorStore.add(List.of(doc));
    }

    private String formatarLinguagens(Set<LinguagemEntity> linguagens) {
        if (linguagens == null || linguagens.isEmpty()) {
            return "";
        }
        return linguagens.stream()
                .map(LinguagemEntity::getNome)
                .sorted()
                .collect(Collectors.joining(", "));
    }

    private Map<UUID, Integer> buscarOcupacoesAtivas(List<UUID> colaboradorIds) {
        if (colaboradorIds == null || colaboradorIds.isEmpty()) {
            return Map.of();
        }
        List<Object[]> linhas = alocacaoRepository.somarDedicacaoAtivaPorColaboradores(colaboradorIds);
        if (linhas == null || linhas.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Integer> mapa = new HashMap<>();
        for (Object[] linha : linhas) {
            mapa.put((UUID) linha[0], ((Number) linha[1]).intValue());
        }
        return mapa;
    }
}
