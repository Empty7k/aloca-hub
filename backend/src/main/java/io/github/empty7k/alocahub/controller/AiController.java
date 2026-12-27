package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.ai.AiIndexacaoService;
import io.github.empty7k.alocahub.ai.AiRagService;
import io.github.empty7k.alocahub.ai.AlocacaoSimulacaoService;
import io.github.empty7k.alocahub.dto.ai.AiAskRequestDTO;
import io.github.empty7k.alocahub.dto.ai.AiAskResponseDTO;
import io.github.empty7k.alocahub.dto.ai.AiReindexacaoResponseDTO;
import io.github.empty7k.alocahub.dto.ai.AiSimulacaoAlocacaoDTO;
import io.github.empty7k.alocahub.dto.ai.AiSimulacaoAlocacaoRequestDTO;
import io.github.empty7k.alocahub.enums.AcaoAuditoria;
import io.github.empty7k.alocahub.service.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Tag(name = "Assistente IA (RAG)", description = "Consultas em linguagem natural, simulação e reindexação vetorial no pgvector")
public class AiController {

    private final AiRagService aiRagService;
    private final AiIndexacaoService aiIndexacaoService;
    private final AlocacaoSimulacaoService alocacaoSimulacaoService;
    private final AuditoriaService auditoriaService;

    @PostMapping("/ask")
    @Operation(summary = "Consultar o assistente de alocação via RAG modular e Tool Calling seguro")
    public ResponseEntity<AiAskResponseDTO> perguntar(@Valid @RequestBody AiAskRequestDTO request) {
        return ResponseEntity.ok(aiRagService.perguntar(request));
    }

    @PostMapping("/reindexar")
    @Operation(summary = "Reindexar colaboradores, candidatos e vagas no pgvector")
    public ResponseEntity<AiReindexacaoResponseDTO> reindexar() {
        return ResponseEntity.ok(aiIndexacaoService.reindexarTudo());
    }

    @PostMapping("/simular-alocacao")
    @Operation(summary = "Simular alocação sem persistência no banco de dados (somente leitura)")
    public ResponseEntity<AiSimulacaoAlocacaoDTO> simularAlocacao(
            @Valid @RequestBody AiSimulacaoAlocacaoRequestDTO request) {
        AiSimulacaoAlocacaoDTO simulacao = alocacaoSimulacaoService.simularAlocacao(
                request.colaboradorId(),
                request.empresaId(),
                request.projeto(),
                request.funcao(),
                request.percentualDedicacao(),
                request.dataInicio(),
                request.dataFimPrevista());

        auditoriaService.registrar(
                AcaoAuditoria.EXECUTAR_FERRAMENTA_IA,
                "AI_SIMULACAO",
                request.colaboradorId().toString(),
                "Simulação REST de alocação (empresaId=" + request.empresaId()
                        + ", viavel=" + simulacao.viavel() + ", efetivada=false)");

        return ResponseEntity.ok(simulacao);
    }
}
