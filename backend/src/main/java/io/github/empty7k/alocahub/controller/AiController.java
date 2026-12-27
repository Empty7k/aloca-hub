package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.ai.AiIndexacaoService;
import io.github.empty7k.alocahub.ai.AiRagService;
import io.github.empty7k.alocahub.dto.ai.AiAskRequestDTO;
import io.github.empty7k.alocahub.dto.ai.AiAskResponseDTO;
import io.github.empty7k.alocahub.dto.ai.AiReindexacaoResponseDTO;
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
@Tag(name = "Assistente IA (RAG)", description = "Consultas em linguagem natural e reindexação vetorial no pgvector")
public class AiController {

    private final AiRagService aiRagService;
    private final AiIndexacaoService aiIndexacaoService;

    @PostMapping("/ask")
    @Operation(summary = "Consultar o assistente de alocação via RAG modular")
    public ResponseEntity<AiAskResponseDTO> perguntar(@Valid @RequestBody AiAskRequestDTO request) {
        return ResponseEntity.ok(aiRagService.perguntar(request));
    }

    @PostMapping("/reindexar")
    @Operation(summary = "Reindexar colaboradores, candidatos e vagas no pgvector")
    public ResponseEntity<AiReindexacaoResponseDTO> reindexar() {
        return ResponseEntity.ok(aiIndexacaoService.reindexarTudo());
    }
}
