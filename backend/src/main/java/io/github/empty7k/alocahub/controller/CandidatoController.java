package io.github.empty7k.alocahub.controller;

import io.github.empty7k.alocahub.dto.candidato.CandidatoRequestDTO;
import io.github.empty7k.alocahub.dto.candidato.CandidatoResponseDTO;
import io.github.empty7k.alocahub.enums.StatusCandidato;
import io.github.empty7k.alocahub.service.CandidatoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/candidatos")
@RequiredArgsConstructor
@Tag(name = "Candidatos", description = "Cadastro e acompanhamento de candidatos")
public class CandidatoController {

    private final CandidatoService candidatoService;

    @PostMapping
    @Operation(summary = "Cadastrar candidato")
    public ResponseEntity<CandidatoResponseDTO> criar(@Valid @RequestBody CandidatoRequestDTO request) {
        CandidatoResponseDTO criado = candidatoService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.id())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar candidato por ID")
    public ResponseEntity<CandidatoResponseDTO> buscarPorId(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(candidatoService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Listar candidatos ativos com paginação e filtros")
    public ResponseEntity<PagedModel<CandidatoResponseDTO>> listar(
            @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(name = "nome", required = false) String nome,
            @RequestParam(name = "status", required = false) StatusCandidato status) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(new PagedModel<>(candidatoService.listar(nome, status, pageable)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar candidato")
    public ResponseEntity<CandidatoResponseDTO> atualizar(
            @PathVariable("id") UUID id,
            @Valid @RequestBody CandidatoRequestDTO request) {
        return ResponseEntity.ok(candidatoService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir candidato logicamente")
    public ResponseEntity<Void> excluir(@PathVariable("id") UUID id) {
        candidatoService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
