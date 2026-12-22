package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.candidatura.AtualizarEtapaCandidaturaRequestDTO;
import io.github.empty7k.alocahub.dto.candidatura.CandidaturaRequestDTO;
import io.github.empty7k.alocahub.dto.candidatura.CandidaturaResponseDTO;
import io.github.empty7k.alocahub.enums.EtapaProcessoSeletivo;
import io.github.empty7k.alocahub.service.CandidaturaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/candidaturas")
@RequiredArgsConstructor
@Tag(name = "Candidaturas", description = "Acompanhamento de candidatos nas etapas do processo seletivo")
public class CandidaturaController {

    private final CandidaturaService candidaturaService;

    @PostMapping
    @Operation(summary = "Registrar candidatura de candidato em uma vaga")
    public ResponseEntity<CandidaturaResponseDTO> criar(@Valid @RequestBody CandidaturaRequestDTO request) {
        CandidaturaResponseDTO criada = candidaturaService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criada.id())
                .toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar candidatura por ID")
    public ResponseEntity<CandidaturaResponseDTO> buscarPorId(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(candidaturaService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Listar candidaturas com paginação e filtros")
    public ResponseEntity<PagedModel<CandidaturaResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "vagaId", required = false) UUID vagaId,
            @RequestParam(name = "candidatoId", required = false) UUID candidatoId,
            @RequestParam(name = "etapa", required = false) EtapaProcessoSeletivo etapa) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "dataCandidatura"));
        return ResponseEntity.ok(new PagedModel<>(candidaturaService.listar(vagaId, candidatoId, etapa, pageable)));
    }

    @PatchMapping("/{id}/etapa")
    @Operation(summary = "Atualizar etapa da candidatura e sincronizar status do candidato")
    public ResponseEntity<CandidaturaResponseDTO> atualizarEtapa(
            @PathVariable("id") UUID id,
            @Valid @RequestBody AtualizarEtapaCandidaturaRequestDTO request) {
        return ResponseEntity.ok(candidaturaService.atualizarEtapa(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir candidatura logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") UUID id) {
        candidaturaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
